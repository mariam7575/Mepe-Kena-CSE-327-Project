package com.mepekena.mepe_kena.cart.strategy;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.mepekena.mepe_kena.cart.CartItem;
import com.mepekena.mepe_kena.store.Product;
import org.springframework.stereotype.Component;

/**
 * Strategy for loose items (meat, vegetables, spices): buy exactly what the recipe needs.
 * Example: 200 g chicken at 32 Tk per 100 g -> 200 g for 64.00 Tk.
 */
@Component
public class ExactWeightStrategy implements PurchaseStrategy {

    @Override
    public CartItem buy(Product product, double qtyNeeded) {
        if (qtyNeeded <= 0) {
            throw new IllegalArgumentException("Quantity needed must be more than 0");
        }
        BigDecimal total = BigDecimal.valueOf(qtyNeeded)
                .divide(BigDecimal.valueOf(product.packSize()), 4, RoundingMode.HALF_UP)
                .multiply(product.price())
                .setScale(2, RoundingMode.HALF_UP);
        return new CartItem(product.name(), qtyNeeded, product.unit(), total, "Exact weight");
    }
}
