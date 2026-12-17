package com.mepekena.mepe_kena.cart;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.mepekena.mepe_kena.store.Product;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lets checkout (order package) read and empty a customer's cart
 * without reaching into the cart package's internal classes.
 */
@Service
public class CartCheckout {

    private final CartRepository carts;

    CartCheckout(CartRepository carts) {
        this.carts = carts;
    }

    @Transactional(readOnly = true)
    public Optional<CheckoutCart> read(long userId) {
        return carts.findByUserId(userId)
                .filter(cart -> !cart.items().isEmpty())
                .map(CartCheckout::toCheckoutCart);
    }

    @Transactional
    public void clear(long userId) {
        carts.findByUserId(userId).ifPresent(carts::delete);
    }

    private static CheckoutCart toCheckoutCart(Cart cart) {
        List<Line> lines = cart.items().stream().map(item -> {
            Product product = item.product();
            return new Line(product.ingredient(), product.name(), product.store(), item.quantity(),
                    product.soldLoose() ? product.unit() : "pack", product.price(), item.lineTotal());
        }).toList();
        BigDecimal subtotal = lines.stream().map(Line::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CheckoutCart(cart.recipeName(), lines, subtotal.setScale(2));
    }

    public record CheckoutCart(String recipeName, List<Line> lines, BigDecimal subtotal) {
    }

    public record Line(String ingredient, String productName, String storeName, BigDecimal quantity, String unit,
                       BigDecimal unitPrice, BigDecimal lineTotal) {
    }
}
