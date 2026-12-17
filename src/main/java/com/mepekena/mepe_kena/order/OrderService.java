package com.mepekena.mepe_kena.order;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

import com.mepekena.mepe_kena.account.AddressBook;
import com.mepekena.mepe_kena.cart.CartCheckout;
import com.mepekena.mepe_kena.cart.CartCheckout.CheckoutCart;
import com.mepekena.mepe_kena.payment.PaymentFactoryRegistry;
import com.mepekena.mepe_kena.payment.PaymentMethod;
import com.mepekena.mepe_kena.payment.PaymentResult;
import com.mepekena.mepe_kena.payment.PaymentType;
import com.mepekena.mepe_kena.store.StockCatalog;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Checkout (Member B): turns the customer's cart into an order.
 *
 * Steps: recheck prices and stock, copy the cart into an order, take the units
 * out of the inventory, take payment, save, empty the cart.
 *
 * The new order starts as PLACED. From there, tracking belongs to Abidjan's
 * delivery package (DeliveryService is the Observer pattern's subject).
 */
@Service
public class OrderService {

    public static final BigDecimal DELIVERY_FEE = new BigDecimal("50.00");

    private final OrderRepository orders;
    private final CartCheckout carts;
    private final AddressBook addresses;
    private final PaymentFactoryRegistry payments;
    private final StockCatalog stock;

    OrderService(OrderRepository orders, CartCheckout carts, AddressBook addresses, PaymentFactoryRegistry payments,
                 StockCatalog stock) {
        this.orders = orders;
        this.carts = carts;
        this.addresses = addresses;
        this.payments = payments;
        this.stock = stock;
    }

    /** Turns the customer's cart into an order, takes payment and empties the cart. */
    @Transactional
    public PlacedOrder placeOrder(long userId, long addressId, PaymentType paymentType) {
        String deliveryLine = addresses.deliveryLine(userId, addressId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose one of your saved addresses."));

        // 1. Prices and stock may have changed since the cart was filled. If so, the cart
        //    has been updated (in its own transaction) and the customer must look again.
        List<String> changes = carts.recheck(userId);
        if (!changes.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Your cart was updated because prices or stock changed. " + String.join(" ", changes)
                            + " Check the new total, then place the order again.");
        }
        CheckoutCart cart = carts.read(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Your cart is empty."));

        CustomerOrder order = new CustomerOrder(userId, addressId, deliveryLine, cart.recipeName(),
                cart.subtotal(), DELIVERY_FEE);
        cart.lines().forEach(line -> order.addItem(new OrderItem(line.ingredient(), line.productName(), line.storeName(),
                line.quantity(), line.unit(), line.unitPrice(), line.lineTotal())));

        // 2. Reserve the stock before taking any money. Fails (and rolls back) if someone else bought it first.
        try {
            // Lock overlapping baskets in the same order, regardless of recipe line order.
            cart.lines().stream()
                    .sorted(Comparator.comparing(CartCheckout.Line::storeName)
                            .thenComparing(CartCheckout.Line::productName))
                    .forEach(line -> stock.take(line.storeName(), line.productName(), line.unitPrice(), line.stockUnits()));
        } catch (StockCatalog.OutOfStock soldOut) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, soldOut.getMessage() + " Remove it or refill your cart.");
        }

        // 3. FACTORY METHOD PATTERN (Abidjan): get the right payment object for the chosen type.
        PaymentMethod method = payments.forType(paymentType).createPaymentMethod();
        PaymentResult result = method.pay(order.getTotal());
        if (!result.success()) {
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED, method.displayName() + " payment failed.");
        }
        order.attachPayment(new OrderPayment(paymentType, result.status(), order.getTotal(), result.reference()));

        orders.saveAndFlush(order);
        carts.clear(userId);
        return PlacedOrder.from(order);
    }
}
