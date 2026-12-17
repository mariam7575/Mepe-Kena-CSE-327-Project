package com.mepekena.mepe_kena.store;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Our own seeded store stock (products + inventory tables) presented as a
 * StoreGateway, so the cart can shop from it exactly like the partner adapters.
 * Only products that are active, from an online store and in stock are offered.
 *
 * It is deliberately not registered as a StoreGateway bean itself: the recipe
 * cart adds it on top of the partner stores via {@link #gateway()}.
 */
@Component
public class StockCatalog {

    private final StoreProductRepository products;
    private final InventoryRepository inventory;

    StockCatalog(StoreProductRepository products, InventoryRepository inventory) {
        this.products = products;
        this.inventory = inventory;
    }

    public StoreGateway gateway() {
        return new StoreGateway() {
            @Override
            public String storeName() {
                return "Mepe Kena stores";
            }

            @Override
            public List<Product> search(String ingredient) {
                return inStock(ingredient);
            }
        };
    }

    @Transactional(readOnly = true)
    public List<Product> inStock(String ingredient) {
        String key = ingredient.trim().toLowerCase(Locale.ROOT);
        return products.findByIngredient_NameAndActiveTrueAndStore_OnlineTrue(key).stream()
                .filter(p -> inventory.findByProduct_Id(p.getId()).map(i -> i.getStockUnits() > 0).orElse(false))
                .map(StoreProduct::toProduct)
                .toList();
    }
}
