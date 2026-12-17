package com.mepekena.mepe_kena.cart;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.mepekena.mepe_kena.account.SignedInAccount;
import com.mepekena.mepe_kena.cart.CartFacade.CartSnapshot;
import com.mepekena.mepe_kena.recipe.RecipeService;
import com.mepekena.mepe_kena.recipe.ShoppingList;
import com.mepekena.mepe_kena.recipe.ShoppingList.Alternative;
import com.mepekena.mepe_kena.recipe.ShoppingList.Basket;
import com.mepekena.mepe_kena.recipe.ShoppingList.Need;
import com.mepekena.mepe_kena.store.StockCatalog;
import com.mepekena.mepe_kena.store.StoreGateway;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Links recipes to the cart (Member B).
 *
 * GET /api/cart/recipes/{slug}/substitutes?servings=2
 *   Lists the ingredients that are out of stock but have an approved substitute,
 *   with the substitute's price and how much more or less it costs. The customer
 *   then accepts or declines each one.
 *
 * PUT /api/cart/recipes/{slug}?servings=2&accept=heavy cream
 *   Fills the cart with everything needed to cook that recipe for that many people.
 *   An out-of-stock ingredient is swapped only if the customer accepted its
 *   substitute; declined ones are left out and listed.
 *
 * The actual shopping still goes through CartFacade (Facade), which uses the
 * store adapters (Adapter) and the buying strategies (Strategy).
 */
@RestController
class RecipeCartController {

    private final ShoppingList shoppingList;
    private final CartFacade cart;
    private final List<StoreGateway> partnerStores;
    private final StockCatalog stock;

    RecipeCartController(ShoppingList shoppingList, CartFacade cart, List<StoreGateway> partnerStores, StockCatalog stock) {
        this.shoppingList = shoppingList;
        this.cart = cart;
        this.partnerStores = partnerStores;
        this.stock = stock;
    }

    record RecipeCartResult(CartSnapshot cart, List<String> substituted, List<String> declined, List<String> unavailable) {
    }

    /**
     * One suggested swap. {@code usualPrice} is what the original normally costs (null if no shop lists it);
     * {@code difference} = substitutePrice - usualPrice (negative means the swap is cheaper).
     */
    record SubstituteOffer(String ingredient, String substitute, BigDecimal amount, String unit, String note,
                           BigDecimal usualPrice, BigDecimal substitutePrice, BigDecimal difference) {
    }

    @GetMapping("/api/cart/recipes/{slug}/substitutes")
    List<SubstituteOffer> substitutes(@PathVariable String slug, @RequestParam(defaultValue = "1") int servings) {
        Basket basket = basket(slug, servings);
        List<StoreGateway> inStock = inStockSources();
        List<StoreGateway> listed = new ArrayList<>(partnerStores);
        listed.add(stock.listedGateway());

        List<SubstituteOffer> offers = new ArrayList<>();
        for (Need need : basket.needs()) {
            if (canBuy(inStock, need.ingredient(), need.unit())) {
                continue;
            }
            firstBuyable(inStock, need).ifPresent(alt -> {
                BigDecimal amount = swapAmount(need, alt);
                BigDecimal substitutePrice = cart.price(inStock, alt.ingredient(), need.unit(), amount).orElseThrow();
                BigDecimal usualPrice = cart.price(listed, need.ingredient(), need.unit(), need.quantity()).orElse(null);
                offers.add(new SubstituteOffer(need.ingredient(), alt.ingredient(), amount, need.unit(), alt.note(),
                        usualPrice, substitutePrice, usualPrice == null ? null : substitutePrice.subtract(usualPrice)));
            });
        }
        return offers;
    }

    @PutMapping("/api/cart/recipes/{slug}")
    RecipeCartResult addRecipe(@AuthenticationPrincipal SignedInAccount account, @PathVariable String slug,
                               @RequestParam(defaultValue = "1") int servings,
                               @RequestParam(required = false) Set<String> accept) {
        Basket basket = basket(slug, servings);
        Set<String> accepted = accept == null ? Set.of() : accept;
        List<StoreGateway> sources = inStockSources();

        List<CartRecipe.Ingredient> toBuy = new ArrayList<>();
        List<String> substituted = new ArrayList<>();
        List<String> declined = new ArrayList<>();
        List<String> unavailable = new ArrayList<>();
        for (Need need : basket.needs()) {
            if (canBuy(sources, need.ingredient(), need.unit())) {
                toBuy.add(new CartRecipe.Ingredient(need.ingredient(), need.quantity(), need.unit(), null));
                continue;
            }
            Optional<Alternative> swap = firstBuyable(sources, need);
            if (swap.isEmpty()) {
                unavailable.add(need.ingredient());
            } else if (!accepted.contains(need.ingredient())) {
                declined.add(need.ingredient());
            } else {
                toBuy.add(new CartRecipe.Ingredient(need.ingredient(), swapAmount(need, swap.get()), need.unit(),
                        swap.get().ingredient()));
                substituted.add(need.ingredient() + " → " + swap.get().ingredient());
            }
        }
        if (toBuy.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "None of this recipe's ingredients are in stock.");
        }

        // Quantities are already scaled, so base servings = servings (scale factor 1).
        CartRecipe recipe = new CartRecipe(basket.recipeTitle(), servings, servings, toBuy);
        return new RecipeCartResult(cart.build(account.id(), recipe, sources), substituted, declined, unavailable);
    }

    @ExceptionHandler(CartFacade.ProductUnavailable.class)
    ProblemDetail unavailable(CartFacade.ProductUnavailable failure) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, failure.getMessage());
    }

    private Basket basket(String slug, int servings) {
        if (servings < RecipeService.MIN_SERVINGS || servings > RecipeService.MAX_SERVINGS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose between 1 and 10 servings.");
        }
        return shoppingList.forRecipe(slug, servings)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipe not found."));
    }

    /** Partner stores (Adapters) plus our own stores' in-stock products. */
    private List<StoreGateway> inStockSources() {
        List<StoreGateway> sources = new ArrayList<>(partnerStores);
        sources.add(stock.gateway());
        return sources;
    }

    private static Optional<Alternative> firstBuyable(List<StoreGateway> sources, Need need) {
        return need.alternatives().stream()
                .filter(alt -> canBuy(sources, alt.ingredient(), need.unit()))
                .findFirst();
    }

    private static BigDecimal swapAmount(Need need, Alternative alt) {
        return need.quantity().multiply(alt.ratio()).setScale(3, RoundingMode.UP);
    }

    private static boolean canBuy(List<StoreGateway> sources, String ingredient, String unit) {
        return sources.stream().flatMap(store -> store.search(ingredient).stream())
                .anyMatch(product -> product.unit().equals(unit));
    }
}
