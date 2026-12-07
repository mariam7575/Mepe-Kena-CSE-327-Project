package com.mepekena.mepe_kena.cart.strategy;

import java.math.BigDecimal;

import com.mepekena.mepe_kena.cart.CartItem;
import com.mepekena.mepe_kena.store.Product;
import org.springframework.stereotype.Component;

/**
 * Strategy for packaged goods: round up to whole packets.
 * Example: 15 ml needed, 250 ml bottle -> buy 1 bottle.
 */
@Component
public class SmallestPacketStrategy implements PurchaseStrategy {

    @Override
    public CartItem buy(Product product, double qtyNeeded) {
        if (qtyNeeded <= 0) {
            throw new IllegalArgumentException("Quantity needed must be more than 0");
        }
        int packs = (int) Math.ceil(qtyNeeded / product.packSize());
        BigDecimal total = product.price().multiply(BigDecimal.valueOf(packs));
        String unit = packs == 1 ? "pack" : "packs";
        return new CartItem(product.name(), packs, unit, total, "Smallest packet");
    }
}
