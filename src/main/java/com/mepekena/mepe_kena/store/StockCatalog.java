package com.mepekena.mepe_kena.store;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Our own seeded store stock (products + inventory tables) presented as a
 * StoreGateway, so the cart can shop from it exactly like the partner adapters.
 * Only products that are active, from an online store and in stock are offered.
 *
 * It is deliberately not registered as a StoreGateway bean itself: the recipe
 * cart adds it on top of the partner stores via {@link #gateway()}.
 *
 * Checkout also uses it to recheck a cart line ({@link #find}) and to take
 * the bought units out of the inventory ({@link #take}).
 */
@Component
public class StockCatalog {

    private final StoreProductRepository products;
    private final InventoryRepository inventory;

    StockCatalog(StoreProductRepository products, InventoryRepository inventory) {
        this.products = products;
        this.inventory = inventory;
    }

    /** Products that are in stock right now. */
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

    /** Every listed product, even when it has run out: used to show what an ingredient usually costs. */
    public StoreGateway listedGateway() {
        return new StoreGateway() {
            @Override
            public String storeName() {
                return "Mepe Kena stores (all listed)";
            }

            @Override
            public List<Product> search(String ingredient) {
                return listed(ingredient);
            }
        };
    }

    @Transactional(readOnly = true)
    public List<Product> inStock(String ingredient) {
        return products.findByIngredient_NameAndActiveTrueAndStore_OnlineTrue(key(ingredient)).stream()
                .filter(p -> stockOf(p) > 0)
                .map(StoreProduct::toProduct)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Product> listed(String ingredient) {
        return products.findByIngredient_NameAndActiveTrue(key(ingredient)).stream()
                .map(StoreProduct::toProduct)
                .toList();
    }

    /** Today's price and stock of one product, or empty if no online store lists it. */
    @Transactional(readOnly = true)
    public Optional<StockedProduct> find(String storeName, String productName) {
        return products.findByStore_NameAndNameAndActiveTrueAndStore_OnlineTrue(storeName, productName)
                .map(p -> new StockedProduct(p.toProduct(), stockOf(p)));
    }

    /**
     * Takes {@code units} out of stock when an order is placed. Lines that came from a
     * partner's own API (a different price than our listing) are not in our inventory,
     * so they are skipped.
     *
     * @throws OutOfStock if there are not enough units left
     */
    @Transactional
    public void take(String storeName, String productName, BigDecimal unitPrice, int units) {
        products.findByStore_NameAndNameAndActiveTrueAndStore_OnlineTrue(storeName, productName)
                .filter(p -> p.getPrice().compareTo(unitPrice) == 0)
                .flatMap(p -> inventory.findByProduct_Id(p.getId()))
                .ifPresent(stock -> {
                    if (!stock.hasAtLeast(units)) {
                        throw new OutOfStock(productName, stock.getStockUnits());
                    }
                    stock.setStockUnits(stock.getStockUnits() - units);
                });
    }

    private int stockOf(StoreProduct product) {
        return inventory.findByProduct_Id(product.getId()).map(Inventory::getStockUnits).orElse(0);
    }

    private static String key(String ingredient) {
        return ingredient.trim().toLowerCase(Locale.ROOT);
    }

    /** A product with how many packs (or priced portions, for loose items) are left. */
    public record StockedProduct(Product product, int stockUnits) {
    }

    public static final class OutOfStock extends RuntimeException {
        public OutOfStock(String productName, int left) {
            super(left == 0 ? productName + " has just sold out."
                    : "Only " + left + " of " + productName + " left.");
        }
    }
}
