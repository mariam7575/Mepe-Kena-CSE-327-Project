package com.mepekena.mepe_kena.cart;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.mepekena.mepe_kena.cart.strategy.ExactWeightStrategy;
import com.mepekena.mepe_kena.store.Product;
import com.mepekena.mepe_kena.store.StockCatalog;
import com.mepekena.mepe_kena.store.StoreGateway;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lets checkout (order package) read and empty a customer's cart
 * without reaching into the cart package's internal classes.
 */
@Service
public class CartCheckout {

    private static final Comparator<Product> CHEAPEST = Comparator.comparing(Product::price);

    private final CartRepository carts;
    private final List<StoreGateway> partnerStores;
    private final StockCatalog stock;
    private final ExactWeightStrategy exactWeight;

    CartCheckout(CartRepository carts, List<StoreGateway> partnerStores, StockCatalog stock,
                 ExactWeightStrategy exactWeight) {
        this.carts = carts;
        this.partnerStores = partnerStores;
        this.stock = stock;
        this.exactWeight = exactWeight;
    }

    @Transactional(readOnly = true)
    public Optional<CheckoutCart> read(long userId) {
        return carts.findByUserId(userId)
                .filter(cart -> !cart.items().isEmpty())
                .map(CartCheckout::toCheckoutCart);
    }

    /**
     * Checks every cart line against today's prices and stock, just before the order is placed.
     * A line whose price changed is repriced; a line nobody can sell any more is removed.
     * Runs in its own transaction so these fixes are saved even though checkout then stops.
     *
     * @return one sentence per change, empty when the cart is still right
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public List<String> recheck(long userId) {
        Optional<Cart> found = carts.findByUserId(userId);
        if (found.isEmpty()) {
            return List.of();
        }
        Cart cart = found.get();
        List<String> changes = new ArrayList<>();
        for (SavedCartItem item : List.copyOf(cart.items())) {
            Product bought = item.product();
            List<Product> offers = offersFor(bought, stockUnits(item));
            if (offers.stream().anyMatch(p -> p.price().compareTo(bought.price()) == 0)) {
                continue;                                     // same product, same price, enough stock
            }
            Optional<Product> now = offers.stream().min(CHEAPEST);
            if (now.isEmpty()) {
                cart.remove(item);
                changes.add(bought.name() + " is out of stock and was removed.");
            } else {
                BigDecimal before = item.lineTotal();
                BigDecimal after = lineTotal(now.get(), item.quantity());
                item.reprice(now.get().price(), after);
                changes.add(bought.name() + " now costs " + after + " Tk (was " + before + " Tk).");
            }
        }
        return changes;
    }

    @Transactional
    public void clear(long userId) {
        carts.findByUserId(userId).ifPresent(carts::delete);
    }

    /** Where the same product can still be bought: our own stock (if enough is left) or the partner's API. */
    private List<Product> offersFor(Product bought, int unitsNeeded) {
        List<Product> offers = new ArrayList<>();
        stock.find(bought.store(), bought.name())
                .filter(listed -> listed.stockUnits() >= unitsNeeded)
                .ifPresent(listed -> offers.add(listed.product()));
        partnerStores.stream()
                .filter(store -> store.storeName().equals(bought.store()))
                .flatMap(store -> store.search(bought.ingredient()).stream())
                .filter(p -> p.name().equals(bought.name()))
                .forEach(offers::add);
        return offers;
    }

    private BigDecimal lineTotal(Product product, BigDecimal quantity) {
        return product.soldLoose()
                ? exactWeight.buy(product, quantity.doubleValue()).price()
                : product.price().multiply(quantity).setScale(2, RoundingMode.HALF_UP);
    }

    /** Packs, or priced portions (e.g. 100 g) for loose items: what the inventory counts. */
    private static int stockUnits(SavedCartItem item) {
        Product product = item.product();
        if (!product.soldLoose()) {
            return item.quantity().setScale(0, RoundingMode.CEILING).intValueExact();
        }
        return item.quantity().divide(BigDecimal.valueOf(product.packSize()), 0, RoundingMode.CEILING).intValueExact();
    }

    private static CheckoutCart toCheckoutCart(Cart cart) {
        List<Line> lines = cart.items().stream().map(item -> {
            Product product = item.product();
            return new Line(product.ingredient(), product.name(), product.store(), item.quantity(),
                    product.soldLoose() ? product.unit() : "pack", product.price(), item.lineTotal(),
                    stockUnits(item));
        }).toList();
        BigDecimal subtotal = lines.stream().map(Line::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CheckoutCart(cart.recipeName(), lines, subtotal.setScale(2));
    }

    public record CheckoutCart(String recipeName, List<Line> lines, BigDecimal subtotal) {
    }

    /** {@code stockUnits}: how many inventory units this line uses up. */
    public record Line(String ingredient, String productName, String storeName, BigDecimal quantity, String unit,
                       BigDecimal unitPrice, BigDecimal lineTotal, int stockUnits) {
    }
}
