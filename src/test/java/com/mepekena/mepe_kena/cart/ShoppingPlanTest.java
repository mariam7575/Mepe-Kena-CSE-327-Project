package com.mepekena.mepe_kena.cart;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShoppingPlanTest {
    @Test
    void doublesServingsAndExcludesBothOriginalAndApprovedPantryItems() {
        var recipe = new CartRecipe("Curry", 2, 4, List.of(
                new CartRecipe.Ingredient("Chicken", new BigDecimal("200"), "g", null),
                new CartRecipe.Ingredient(" Onion ", BigDecimal.ONE, "g", "shallot"),
                new CartRecipe.Ingredient("oil", BigDecimal.ONE, "ml", "Mustard  Oil")));
        var plan = ShoppingPlan.forRecipe(recipe, Set.of("onion", "mustard oil"));
        assertEquals(Set.of("onion", "mustard oil"), plan.exclusions());
        assertEquals(1, plan.quantities().size());
        assertEquals(new BigDecimal("400.000"),
                plan.quantities().get(new ShoppingPlan.ShoppingIngredient("chicken", "g")));
    }

    @Test
    void mergesSubstitutionsBeforeRoundingAndKeepsUnitsSeparate() {
        var recipe = new CartRecipe("Soup", 3, 1, List.of(
                new CartRecipe.Ingredient("stock", BigDecimal.ONE, "ml", "broth"),
                new CartRecipe.Ingredient("Broth", new BigDecimal("2"), "ml", null),
                new CartRecipe.Ingredient("broth", BigDecimal.ONE, "g", null)));
        var plan = ShoppingPlan.forRecipe(recipe, Set.of());
        assertEquals(new BigDecimal("1.000"), plan.quantities().get(new ShoppingPlan.ShoppingIngredient("broth", "ml")));
        assertEquals(new BigDecimal("0.334"), plan.quantities().get(new ShoppingPlan.ShoppingIngredient("broth", "g")));
        assertTrue(ShoppingPlan.forRecipe(recipe, Set.of("broth")).quantities().isEmpty());
    }
}
