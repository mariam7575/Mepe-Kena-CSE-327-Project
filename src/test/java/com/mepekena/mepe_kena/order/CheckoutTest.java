package com.mepekena.mepe_kena.order;

import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.mepekena.mepe_kena.payment.PaymentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:checkout_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@AutoConfigureMockMvc
class CheckoutTest {

    @Autowired
    private OrderService orders;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MockMvc mvc;

    private long userId;
    private long addressId;

    @BeforeEach
    void customerWithCartAndAddress() {
        String email = "buyer" + System.nanoTime() + "@example.com";
        jdbc.update("INSERT INTO users (email, display_name, password_hash) VALUES (?, 'Buyer', 'not-a-real-hash')", email);
        userId = jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email);
        jdbc.update("""
                INSERT INTO addresses (user_id, recipient_name, phone_number, street_address, city)
                VALUES (?, 'Test Buyer', '01700000000', 'Road 1', 'Dhaka')""", userId);
        addressId = jdbc.queryForObject("SELECT id FROM addresses WHERE user_id = ?", Long.class, userId);
        jdbc.update("INSERT INTO carts (user_id, recipe_name, servings) VALUES (?, 'Red Masoor Dal', 2)", userId);
        long cartId = jdbc.queryForObject("SELECT id FROM carts WHERE user_id = ?", Long.class, userId);
        jdbc.update("""
                INSERT INTO cart_items (cart_id, ingredient, store_name, product_name, pack_size, product_unit,
                                        unit_price, sold_loose, quantity, line_total)
                VALUES (?, 'red lentils', 'FreshMart', 'Red Masoor Dal 500g', 500, 'g', 75.00, FALSE, 1, 75.00),
                       (?, 'onion', 'FreshMart', 'Onion (loose)', 100, 'g', 9.00, TRUE, 60, 5.40)""",
                cartId, cartId);
    }

    @Test
    void placingAnOrderCopiesTheCartTakesPaymentAndEmptiesTheCart() {
        PlacedOrder order = orders.placeOrder(userId, addressId, PaymentType.CASH_ON_DELIVERY);
        long id = Long.parseLong(order.id());

        assertThat(order.total()).isEqualByComparingTo("130.40");          // 80.40 + 50 delivery
        assertThat(order.recipe()).isEqualTo("Red Masoor Dal");
        assertThat(order.paymentMethod()).isEqualTo("CASH_ON_DELIVERY");
        assertThat(jdbc.queryForObject("SELECT status FROM orders WHERE id = ?", String.class, id)).isEqualTo("PLACED");
        assertThat(jdbc.queryForList("SELECT ingredient || ':' || unit FROM order_items WHERE order_id = ? ORDER BY id",
                String.class, id)).containsExactly("red lentils:pack", "onion:g");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM payments WHERE order_id = ?", Integer.class, id)).isOne();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM carts WHERE user_id = ?", Integer.class, userId)).isZero();
        // Nothing goes to the pantry yet: that happens on delivery (delivery.PantryObserver).
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM pantry_items WHERE user_id = ?", Integer.class, userId)).isZero();
    }

    @Test
    void takesTheBoughtUnitsOutOfStock() {
        int before = stockOf("Red Masoor Dal 500g");
        orders.placeOrder(userId, addressId, PaymentType.CASH_ON_DELIVERY);
        assertThat(stockOf("Red Masoor Dal 500g")).isEqualTo(before - 1);
    }

    @Test
    void aChangedPriceUpdatesTheCartAndStopsCheckoutOnce() {
        // The cart was filled when the dal cost 70 Tk; today it costs 75 Tk.
        jdbc.update("UPDATE cart_items SET unit_price = 70.00, line_total = 70.00 WHERE product_name = 'Red Masoor Dal 500g' "
                + "AND cart_id = (SELECT id FROM carts WHERE user_id = ?)", userId);

        assertThatThrownBy(() -> orders.placeOrder(userId, addressId, PaymentType.CASH_ON_DELIVERY))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(e.getReason()).contains("Red Masoor Dal 500g now costs 75.00 Tk (was 70.00 Tk).");
                });
        // The new price was saved, so the second try goes through at the right total.
        assertThat(jdbc.queryForObject("SELECT line_total FROM cart_items WHERE product_name = 'Red Masoor Dal 500g' "
                + "AND cart_id = (SELECT id FROM carts WHERE user_id = ?)", java.math.BigDecimal.class, userId))
                .isEqualByComparingTo("75.00");
        assertThat(orders.placeOrder(userId, addressId, PaymentType.CASH_ON_DELIVERY).total()).isEqualByComparingTo("130.40");
    }

    @Test
    void aSoldOutProductIsRemovedFromTheCart() {
        setStock("Red Masoor Dal 500g", 0);
        try {
            assertThatThrownBy(() -> orders.placeOrder(userId, addressId, PaymentType.BKASH))
                    .isInstanceOfSatisfying(ResponseStatusException.class,
                            e -> assertThat(e.getReason()).contains("Red Masoor Dal 500g is out of stock and was removed."));
            assertThat(jdbc.queryForList("SELECT product_name FROM cart_items c JOIN carts k ON k.id = c.cart_id "
                    + "WHERE k.user_id = ?", String.class, userId)).containsExactly("Onion (loose)");
        } finally {
            setStock("Red Masoor Dal 500g", 40);
        }
    }

    @Test
    void onlyOneBuyerGetsTheLastPack() throws Exception {
        long firstBuyer = userId;
        long firstAddress = addressId;
        customerWithCartAndAddress();
        var start = new CyclicBarrier(2);
        String dal = "Red Masoor Dal 500g";
        int before = stockOf(dal);
        int onions = stockOf("Onion (loose)");
        setStock(dal, 1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var first = workers.submit(() -> buy(start, firstBuyer, firstAddress));
            var second = workers.submit(() -> buy(start, userId, addressId));
            assertThat(java.util.List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(HttpStatus.OK, HttpStatus.CONFLICT);
            assertThat(stockOf(dal)).isZero();
            assertThat(stockOf("Onion (loose)")).isEqualTo(onions - 1);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM orders WHERE user_id IN (?, ?)",
                    Integer.class, firstBuyer, userId)).isOne();
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM payments p JOIN orders o ON p.order_id=o.id "
                    + "WHERE o.user_id IN (?, ?)", Integer.class, firstBuyer, userId)).isOne();
        } finally {
            setStock(dal, before);
            setStock("Onion (loose)", onions);
        }
    }

    private HttpStatus buy(CyclicBarrier start, long buyer, long address) throws Exception {
        start.await(10, TimeUnit.SECONDS);
        try {
            orders.placeOrder(buyer, address, PaymentType.CASH_ON_DELIVERY);
            return HttpStatus.OK;
        } catch (ResponseStatusException conflict) {
            if (!conflict.getStatusCode().equals(HttpStatus.CONFLICT)) throw conflict;
            return HttpStatus.CONFLICT;
        }
    }

    private int stockOf(String product) {
        return jdbc.queryForObject("SELECT stock_units FROM inventory "
                + "WHERE product_id = (SELECT id FROM products WHERE name = ? AND store_id = (SELECT id FROM stores WHERE name = 'FreshMart'))", Integer.class, product);
    }

    private void setStock(String product, int units) {
        jdbc.update("UPDATE inventory SET stock_units = ? "
                + "WHERE product_id = (SELECT id FROM products WHERE name = ? AND store_id = (SELECT id FROM stores WHERE name = 'FreshMart'))", units, product);
    }

    @Test
    void refusesEmptyCartsAndOtherPeoplesAddresses() {
        orders.placeOrder(userId, addressId, PaymentType.BKASH);

        assertThatThrownBy(() -> orders.placeOrder(userId, addressId, PaymentType.BKASH))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        assertThatThrownBy(() -> orders.placeOrder(userId, addressId + 999, PaymentType.BKASH))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void checkoutNeedsSignIn() throws Exception {
        mvc.perform(post("/api/checkout").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is4xxClientError());
    }
}
