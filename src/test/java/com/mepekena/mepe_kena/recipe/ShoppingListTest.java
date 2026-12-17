package com.mepekena.mepe_kena.recipe;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:shopping_list_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
class ShoppingListTest {

    @Autowired
    private ShoppingList shoppingList;

    private ShoppingList.Need need(String slug, int servings, String ingredient) {
        return shoppingList.forRecipe(slug, servings).orElseThrow().needs().stream()
                .filter(n -> n.ingredient().equals(ingredient)).findFirst().orElseThrow();
    }

    @Test
    void convertsKitchenMeasuresToShopUnits() {
        // 2 cloves garlic x 5 g = 10 g
        assertThat(need("palong-shak", 1, "garlic").quantity()).isEqualByComparingTo("10");
        // 2 tbsp mustard oil = 6 tsp x 5 ml = 30 ml, doubled for 2 servings
        ShoppingList.Need oil = need("beef-bhuna", 2, "mustard oil");
        assertThat(oil.quantity()).isEqualByComparingTo("60");
        assertThat(oil.unit()).isEqualTo("ml");
        // 1/4 tsp turmeric x 3 g = 0.75 g
        assertThat(need("red-masoor-dal", 1, "turmeric powder").quantity()).isEqualByComparingTo("0.75");
    }

    @Test
    void skipsWaterAndListsSubstitutes() {
        assertThat(shoppingList.forRecipe("red-masoor-dal", 1).orElseThrow().needs())
                .extracting(ShoppingList.Need::ingredient).doesNotContain("water");
        assertThat(need("marry-me-chicken", 1, "heavy cream").alternatives())
                .extracting(ShoppingList.Alternative::ingredient).containsExactly("cooking cream");
    }
}
