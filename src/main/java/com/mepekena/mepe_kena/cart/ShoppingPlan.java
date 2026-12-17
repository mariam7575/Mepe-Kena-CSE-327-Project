package com.mepekena.mepe_kena.cart;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

record ShoppingPlan(Map<ShoppingIngredient, BigDecimal> quantities, Set<String> exclusions) {
    static ShoppingPlan forRecipe(CartRecipe recipe, Set<String> onHand) {
        Set<String> exclusions = new LinkedHashSet<>();
        Map<ShoppingIngredient, BigDecimal> requirements = new LinkedHashMap<>();

        for (CartRecipe.Ingredient ingredient : recipe.ingredients()) {
            String original = normalize(ingredient.name());
            String selected = ingredient.approvedSubstitute() == null || ingredient.approvedSubstitute().isBlank()
                    ? original : normalize(ingredient.approvedSubstitute());
            if (onHand.contains(original)) {
                exclusions.add(original);
            } else if (onHand.contains(selected)) {
                exclusions.add(selected);
            } else {
                requirements.merge(new ShoppingIngredient(selected, ingredient.unit()), ingredient.quantity(), BigDecimal::add);
            }
        }

        // Combine equivalent requirements before rounding to avoid buying extra packs.
        requirements.replaceAll((ingredient, quantity) -> quantity
                .multiply(BigDecimal.valueOf(recipe.servings()))
                .divide(BigDecimal.valueOf(recipe.baseServings()), 3, RoundingMode.CEILING));
        return new ShoppingPlan(requirements, exclusions);
    }

    private static String normalize(String ingredient) {
        String normalized = PantryItem.normalize(ingredient);
        if (normalized.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingredient name is too long");
        }
        return normalized;
    }

    record ShoppingIngredient(String name, String unit) {
    }

}
