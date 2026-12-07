package com.mepekena.mepe_kena.cart.strategy;

import com.mepekena.mepe_kena.cart.CartItem;
import com.mepekena.mepe_kena.store.Product;

public interface PurchaseStrategy {
    CartItem buy(Product product, double qtyNeeded);
}
