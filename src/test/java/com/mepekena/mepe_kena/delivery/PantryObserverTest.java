package com.mepekena.mepe_kena.delivery;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pantry_observer_test")
class PantryObserverTest {

    @Autowired
    private DeliveryService delivery;

    @Autowired
    private JdbcTemplate db;

    @Test
    void packLeftoversReachThePantryOnlyOnceDelivered() {
        db.update("INSERT INTO users (email, display_name, password_hash) VALUES ('cook@example.org', 'Cook', 'not-a-real-hash')");
        long userId = db.queryForObject("SELECT id FROM users WHERE email = 'cook@example.org'", Long.class);
        db.update("INSERT INTO orders (id, user_id, delivery_address, subtotal, total) VALUES (777, ?, 'Dhaka', 250, 250)", userId);
        db.update("""
                INSERT INTO order_items (order_id, ingredient, product_name, store_name, quantity, unit, unit_price, line_total)
                VALUES (777, 'turmeric powder', 'Turmeric Powder 100g', 'FreshMart', 1, 'pack', 60, 60),
                       (777, 'onion', 'Onion (loose)', 'FreshMart', 200, 'g', 0.09, 18)""");

        String previous = "placed-777";
        for (String stage : new String[] {"Confirmed", "Preparing", "Dispatched"}) {
            previous = delivery.change(777, new DeliveryService.Change(stage, previous, null, null)).latest().eventId();
        }
        assertThat(pantry(userId)).isEmpty();
        assertThat(delivery.list(userId).getFirst().recipe()).isEqualTo("Groceries");   // default recipe name

        delivery.change(777, new DeliveryService.Change("Delivered", previous, null, null));
        assertThat(pantry(userId)).containsExactly("turmeric powder");   // the loose onion has no leftovers
    }

    private java.util.List<String> pantry(long userId) {
        return db.queryForList("SELECT ingredient FROM pantry_items WHERE user_id = ?", String.class, userId);
    }
}
