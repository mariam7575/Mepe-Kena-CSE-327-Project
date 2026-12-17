package com.mepekena.mepe_kena.cart;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.mepekena.mepe_kena.account.AccountService;
import com.mepekena.mepe_kena.cart.strategy.ExactWeightStrategy;
import com.mepekena.mepe_kena.cart.strategy.PurchaseStrategy;
import com.mepekena.mepe_kena.cart.strategy.SmallestPacketStrategy;
import com.mepekena.mepe_kena.store.Product;
import com.mepekena.mepe_kena.store.StoreGateway;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Single entry point for the signed-in shopper. Resolve pantry and serving
 * needs, quote through store adapters and purchase strategies, then save
 * only after every ingredient has a matching product.
 */
@Service
class CartFacade {
    private final AccountService accounts;
    private final CartRepository carts;
    private final PantryRepository pantry;
    private final List<StoreGateway> stores;
    private final ExactWeightStrategy exactWeight;
    private final SmallestPacketStrategy smallestPacket;

    CartFacade(AccountService accounts, CartRepository carts, PantryRepository pantry,
               List<StoreGateway> stores, ExactWeightStrategy exactWeight, SmallestPacketStrategy smallestPacket) {
        this.accounts = accounts;
        this.carts = carts;
        this.pantry = pantry;
        this.stores = stores;
        this.exactWeight = exactWeight;
        this.smallestPacket = smallestPacket;
    }

    @Transactional(readOnly = true)
    CartSnapshot get(long userId) {
        return carts.findByUserId(userId).map(CartSnapshot::from).orElseGet(CartSnapshot::empty);
    }

    @Transactional
    CartSnapshot build(long userId, CartRecipe recipe) {
        return build(userId, recipe, stores);
    }

    /** Same as above, but shops from the given stores (e.g. partner stores plus our own stock). */
    @Transactional
    CartSnapshot build(long userId, CartRecipe recipe, List<StoreGateway> sources) {
        accounts.lockUser(userId);
        Set<String> onHand = pantry.findAllByUserIdOrderByIngredient(userId).stream()
                .map(PantryItem::ingredient).collect(Collectors.toSet());
        ShoppingPlan plan = ShoppingPlan.forRecipe(recipe, onHand);
        List<SavedCartItem> items = plan.quantities().entrySet().stream()
                .map(entry -> quote(sources, entry.getKey(), entry.getValue()))
                .toList();

        Cart cart = carts.findByUserId(userId).orElseGet(() -> new Cart(userId));
        cart.replace(recipe.recipeName().strip(), recipe.servings(), items, plan.exclusions());
        return CartSnapshot.from(carts.saveAndFlush(cart));
    }

    @Transactional
    CartSnapshot changeQuantity(long userId, long itemId, BigDecimal quantity) {
        accounts.lockUser(userId);
        Cart cart = requiredCart(userId);
        SavedCartItem item = cart.findItem(itemId).orElseThrow(CartFacade::itemNotFound);
        Product product = item.product();
        if (!product.soldLoose() && quantity.stripTrailingZeros().scale() > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a whole number of packs");
        }
        BigDecimal price = product.soldLoose()
                ? exactWeight.buy(product, quantity.doubleValue()).price()
                : product.price().multiply(quantity).setScale(2);
        item.changeQuantity(quantity, price);
        return CartSnapshot.from(cart);
    }

    @Transactional
    CartSnapshot remove(long userId, long itemId) {
        accounts.lockUser(userId);
        Cart cart = requiredCart(userId);
        cart.remove(cart.findItem(itemId).orElseThrow(CartFacade::itemNotFound));
        return CartSnapshot.from(cart);
    }

    /** Cheapest price for buying {@code quantity} of an ingredient from these stores, if any sells it. */
    Optional<BigDecimal> price(List<StoreGateway> sources, String ingredient, String unit, BigDecimal quantity) {
        try {
            return Optional.of(quote(sources, new ShoppingPlan.ShoppingIngredient(ingredient, unit), quantity).lineTotal());
        } catch (ProductUnavailable nothingSold) {
            return Optional.empty();
        }
    }

    private SavedCartItem quote(List<StoreGateway> sources, ShoppingPlan.ShoppingIngredient ingredient, BigDecimal quantity) {
        PurchaseOption best = sources.stream().flatMap(store -> store.search(ingredient.name()).stream())
                .filter(product -> product.unit().equals(ingredient.unit()))
                .map(product -> {
                    PurchaseStrategy strategy = product.soldLoose() ? exactWeight : smallestPacket;
                    return new PurchaseOption(product, strategy.buy(product, quantity.doubleValue()));
                })
                .min(Comparator.comparing((PurchaseOption option) -> option.purchase().price())
                        .thenComparing(option -> option.product().store())
                        .thenComparing(option -> option.product().name()))
                .orElseThrow(() -> new ProductUnavailable(ingredient.name()));
        return new SavedCartItem(ingredient.name(), best.product(), best.purchase());
    }

    private Cart requiredCart(long userId) {
        return carts.findByUserId(userId).orElseThrow(CartFacade::itemNotFound);
    }

    private static ResponseStatusException itemNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    private record PurchaseOption(Product product, CartItem purchase) {
    }

    static final class ProductUnavailable extends RuntimeException {
        ProductUnavailable(String ingredient) {
            super("No matching product is available for " + ingredient + ".");
        }
    }

    record CartSnapshot(String id, String recipeName, Integer servings, List<Line> items,
                        List<String> pantryExclusions, BigDecimal subtotal) {
        static CartSnapshot empty() {
            return new CartSnapshot(null, null, null, List.of(), List.of(), BigDecimal.ZERO.setScale(2));
        }

        static CartSnapshot from(Cart cart) {
            List<Line> lines = cart.items().stream().map(Line::from).toList();
            BigDecimal subtotal = lines.stream().map(Line::lineTotal).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
            return new CartSnapshot(cart.id().toString(), cart.recipeName(), cart.servings(),
                    lines, cart.pantryExclusions().stream().sorted().toList(), subtotal);
        }
    }

    record Line(String id, String ingredient, String productName, String storeName, BigDecimal quantity,
                String unit, boolean soldLoose, double packSize, String productUnit, BigDecimal lineTotal) {
        static Line from(SavedCartItem item) {
            Product product = item.product();
            return new Line(item.id().toString(), product.ingredient(), product.name(), product.store(),
                    item.quantity(), product.soldLoose() ? product.unit() : "pack", product.soldLoose(),
                    product.packSize(), product.unit(), item.lineTotal());
        }
    }
}
