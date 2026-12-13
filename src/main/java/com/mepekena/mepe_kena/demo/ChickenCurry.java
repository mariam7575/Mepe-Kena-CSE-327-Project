package com.mepekena.mepe_kena.demo;

import java.util.List;

public final class ChickenCurry {
    public static final String NAME = "Chicken Curry";
    public static final int BASE_SERVINGS = 2;
    public static final List<Ingredient> INGREDIENTS = List.of(
            new Ingredient("mustard oil", 15, "ml"),
            new Ingredient("chicken", 200, "g"),
            new Ingredient("onion", 150, "g")
    );

    private ChickenCurry() {
    }

    public record Ingredient(String name, int quantity, String unit) {
    }
}
