package com.mepekena.mepe_kena.recipe;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:recipe_api_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@AutoConfigureMockMvc
class RecipeControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void listsAllRecipesWithoutSigningIn() throws Exception {
        mvc.perform(get("/api/recipes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].title").value("Beef Bhuna"));
    }

    @Test
    void searchesAndFilters() throws Exception {
        mvc.perform(get("/api/recipes").param("q", "spinach"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].slug").value("palong-shak"));
        mvc.perform(get("/api/recipes").param("tag", "VEGETARIAN"))
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void filtersByCuisineAndListsCuisines() throws Exception {
        mvc.perform(get("/api/recipes/cuisines"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0]").value("Bangladeshi"));
        mvc.perform(get("/api/recipes").param("cuisine", "bangladeshi"))
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/recipes").param("cuisine", "Bangladeshi").param("tag", "VEGETARIAN"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].slug").value("palong-shak"));
    }

    @Test
    void scalesARecipeToTwoServings() throws Exception {
        mvc.perform(get("/api/recipes/beef-bhuna").param("servings", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servings").value(2))
                .andExpect(jsonPath("$.ingredients[0].name").value("beef"))
                .andExpect(jsonPath("$.ingredients[0].quantity").value(400))
                .andExpect(jsonPath("$.steps", hasSize(6)));
    }

    @Test
    void rejectsUnknownRecipesAndBadServings() throws Exception {
        mvc.perform(get("/api/recipes/pizza")).andExpect(status().isNotFound());
        mvc.perform(get("/api/recipes/beef-bhuna").param("servings", "0")).andExpect(status().isBadRequest());
    }
}
