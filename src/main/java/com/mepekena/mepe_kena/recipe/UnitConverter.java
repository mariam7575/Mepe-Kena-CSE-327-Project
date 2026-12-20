package com.mepekena.mepe_kena.recipe;

import java.math.BigDecimal;

import com.mepekena.mepe_kena.ingredient.Ingredient;

/**
 * Strategy: how one recipe unit (tsp, cup, clove...) becomes the grams or
 * millilitres that shops sell in. ShoppingList keeps one converter per unit.
 */
@FunctionalInterface
interface UnitConverter {

    /** The amount in the ingredient's shop unit, or null if it can't be converted. */
    BigDecimal convert(Ingredient ingredient, BigDecimal amount);
}
