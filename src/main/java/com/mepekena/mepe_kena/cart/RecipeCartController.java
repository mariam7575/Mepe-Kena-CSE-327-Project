package com.mepekena.mepe_kena.cart;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Links recipes to the cart (Member B).
 *
 * PUT /api/cart/recipes/{slug}?servings=2
 *   Fills the cart with everything needed to cook that recipe for that many people.
 *   Ingredients that are out of stock are swapped for an approved substitute when
 *   one is available; otherwise they are listed as unavailable.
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

    record RecipeCartResult(CartSnapshot cart, List<String> substituted, List<String> unavailable) {
    }

    @PutMapping("/api/cart/recipes/{slug}")
    RecipeCartResult addRecipe(@AuthenticationPrincipal SignedInAccount account, @PathVariable String slug,
                               @RequestParam(defaultValue = "1") int servings) {
        if (servings < RecipeService.MIN_SERVINGS || servings > RecipeService.MAX_SERVINGS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose between 1 and 10 servings.");
        }
        Basket basket = shoppingList.forRecipe(slug, servings)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipe not found."));

        List<StoreGateway> sources = new ArrayList<>(partnerStores);
        sources.add(stock.gateway());

        List<CartRecipe.Ingredient> toBuy = new ArrayList<>();
        List<String> substituted = new ArrayList<>();
        List<String> unavailable = new ArrayList<>();
        for (Need need : basket.needs()) {
            if (canBuy(sources, need.ingredient(), need.unit())) {
                toBuy.add(new CartRecipe.Ingredient(need.ingredient(), need.quantity(), need.unit(), null));
                continue;
            }
            Optional<Alternative> swap = need.alternatives().stream()
                    .filter(alt -> canBuy(sources, alt.ingredient(), need.unit()))
                    .findFirst();
            if (swap.isPresent()) {
                BigDecimal amount = need.quantity().multiply(swap.get().ratio()).setScale(3, RoundingMode.UP);
                toBuy.add(new CartRecipe.Ingredient(need.ingredient(), amount, need.unit(), swap.get().ingredient()));
                substituted.add(need.ingredient() + " → " + swap.get().ingredient());
            } else {
                unavailable.add(need.ingredient());
            }
        }
        if (toBuy.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "None of this recipe's ingredients are in stock.");
        }

        // Quantities are already scaled, so base servings = servings (scale factor 1).
        CartRecipe recipe = new CartRecipe(basket.recipeTitle(), servings, servings, toBuy);
        return new RecipeCartResult(cart.build(account.id(), recipe, sources), substituted, unavailable);
    }

    @ExceptionHandler(CartFacade.ProductUnavailable.class)
    ProblemDetail unavailable(CartFacade.ProductUnavailable failure) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, failure.getMessage());
    }

    private static boolean canBuy(List<StoreGateway> sources, String ingredient, String unit) {
        return sources.stream().flatMap(store -> store.search(ingredient).stream())
                .anyMatch(product -> product.unit().equals(unit));
    }
}
