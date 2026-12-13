package com.mepekena.mepe_kena.cart;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

record CartRecipe(
        @NotBlank @Size(max = 120) String recipeName,
        @Min(1) @Max(100) int baseServings,
        @Min(1) @Max(100) int servings,
        @NotNull @Size(min = 1, max = 50) List<@NotNull @Valid Ingredient> ingredients
) {
    record Ingredient(
            @NotBlank @Size(max = 100) String name,
            @NotNull @DecimalMin("0.001") @Digits(integer = 5, fraction = 3) BigDecimal quantity,
            @NotNull @Pattern(regexp = "g|ml|each") String unit,
            @Size(max = 100) String approvedSubstitute
    ) {
    }
}
