package com.mepekena.mepe_kena.cart;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.stream.Stream;

import com.mepekena.mepe_kena.ingredient.Ingredient;
import com.mepekena.mepe_kena.ingredient.IngredientRepository;
import com.mepekena.mepe_kena.ingredient.PurchaseType;
import com.mepekena.mepe_kena.recipe.RecipeService;
import com.mepekena.mepe_kena.store.InventoryRepository;
import com.mepekena.mepe_kena.store.Product;
import com.mepekena.mepe_kena.store.StoreProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
record RecipeCatalogCart(RecipeService recipes, IngredientRepository ingredients,
                         StoreProductRepository products, InventoryRepository inventory) {
    CartRecipe load(String slug, int servings) {
        var recipe = recipes.find(slug, servings)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var lines = new ArrayList<CartRecipe.Ingredient>();
        for (var line : recipe.ingredients()) {
            if (line.optional()) continue;
            var item = ingredients.findByName(line.name()).orElseThrow();
            if (item.getPurchaseType() == PurchaseType.NOT_SOLD) continue;
            var amount = line.quantity().multiply(factor(item, line.unit()));
            lines.add(new CartRecipe.Ingredient(line.name(), amount, item.getRetailUnit(), null));
        }
        // RecipeService has already scaled the ingredients.
        return new CartRecipe(recipe.title(), servings, servings, lines);
    }

    private BigDecimal factor(Ingredient item, String unit) {
        if (unit.equals(item.getRetailUnit())) return BigDecimal.ONE;
        var teaspoon = "ml".equals(item.getRetailUnit()) ? BigDecimal.valueOf(5) : item.getGramsPerTsp();
        if (("piece".equals(unit) || "clove".equals(unit)) && item.getGramsPerPiece() != null)
            return item.getGramsPerPiece();
        if (teaspoon != null) {
            if ("tsp".equals(unit)) return teaspoon;
            if ("tbsp".equals(unit)) return teaspoon.multiply(BigDecimal.valueOf(3));
            if ("pinch".equals(unit)) return teaspoon.divide(BigDecimal.valueOf(16));
        }
        throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "Missing conversion for " + item.getName());
    }

    Stream<Product> available(String name, BigDecimal quantity) {
        return products.findByIngredient_NameAndActiveTrueAndStore_OnlineTrue(name).stream()
                .filter(product -> inventory.findByProduct_Id(product.getId())
                        .map(stock -> product.getPackSize().multiply(BigDecimal.valueOf(stock.getStockUnits()))
                                .compareTo(quantity) >= 0).orElse(false))
                .map(product -> product.toProduct());
    }
}
