package com.mepekena.mepe_kena.recipe;

import java.math.BigDecimal;

import com.mepekena.mepe_kena.ingredient.Ingredient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Every recipe unit, for an ingredient sold in g (3 g per tsp, 5 g per piece) and one sold in ml. */
class UnitConversionTest {

    private static Ingredient ingredient(String retailUnit, String gramsPerTsp, String gramsPerPiece) {
        Ingredient ingredient = mock(Ingredient.class);
        when(ingredient.getRetailUnit()).thenReturn(retailUnit);
        when(ingredient.getGramsPerTsp()).thenReturn(gramsPerTsp == null ? null : new BigDecimal(gramsPerTsp));
        when(ingredient.getGramsPerPiece()).thenReturn(gramsPerPiece == null ? null : new BigDecimal(gramsPerPiece));
        return ingredient;
    }

    @ParameterizedTest
    @CsvSource({"g,2,2", "tsp,2,6", "tbsp,2,18", "cup,2,288", "pinch,2,0.375", "piece,2,10", "clove,2,10"})
    void convertsToGrams(String unit, BigDecimal amount, BigDecimal grams) {
        assertThat(ShoppingList.toRetailAmount(ingredient("g", "3", "5"), amount, unit).orElseThrow())
                .isEqualByComparingTo(grams);
    }

    @ParameterizedTest
    @CsvSource({"ml,2,2", "tsp,2,10", "tbsp,2,30", "cup,2,480", "pinch,2,0.625"})
    void convertsToMillilitres(String unit, BigDecimal amount, BigDecimal ml) {
        assertThat(ShoppingList.toRetailAmount(ingredient("ml", null, null), amount, unit).orElseThrow())
                .isEqualByComparingTo(ml);
    }

    @Test
    void isEmptyWhenItCannotBeConverted() {
        Ingredient noWeights = ingredient("g", null, null);
        assertThat(ShoppingList.toRetailAmount(noWeights, BigDecimal.ONE, "handful")).isEmpty();
        assertThat(ShoppingList.toRetailAmount(noWeights, BigDecimal.ONE, "tsp")).isEmpty();
        assertThat(ShoppingList.toRetailAmount(noWeights, BigDecimal.ONE, "clove")).isEmpty();
    }
}
