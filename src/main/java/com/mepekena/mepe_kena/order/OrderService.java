package com.mepekena.mepe_kena.order;

import java.math.BigDecimal;

import com.mepekena.mepe_kena.account.AddressBook;
import com.mepekena.mepe_kena.cart.CartCheckout;
import com.mepekena.mepe_kena.cart.CartCheckout.CheckoutCart;
import com.mepekena.mepe_kena.payment.PaymentFactoryRegistry;
import com.mepekena.mepe_kena.payment.PaymentMethod;
import com.mepekena.mepe_kena.payment.PaymentResult;
import com.mepekena.mepe_kena.payment.PaymentType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Checkout (Member B): turns the customer's cart into an order.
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

    OrderService(OrderRepository orders, CartCheckout carts, AddressBook addresses, PaymentFactoryRegistry payments) {
        this.orders = orders;
        this.carts = carts;
        this.addresses = addresses;
        this.payments = payments;
    }

    /** Turns the customer's cart into an order, takes payment and empties the cart. */
    @Transactional
    public PlacedOrder placeOrder(long userId, long addressId, PaymentType paymentType) {
        CheckoutCart cart = carts.read(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Your cart is empty."));
        String deliveryLine = addresses.deliveryLine(userId, addressId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose one of your saved addresses."));

        CustomerOrder order = new CustomerOrder(userId, addressId, deliveryLine, cart.recipeName(),
                cart.subtotal(), DELIVERY_FEE);
        cart.lines().forEach(line -> order.addItem(new OrderItem(line.ingredient(), line.productName(), line.storeName(),
                line.quantity(), line.unit(), line.unitPrice(), line.lineTotal())));

        // FACTORY METHOD PATTERN (Abidjan): get the right payment object for the chosen type.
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
