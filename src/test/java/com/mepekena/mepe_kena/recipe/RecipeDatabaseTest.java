package com.mepekena.mepe_kena.recipe;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import com.mepekena.mepe_kena.database.ConnectionPoolManager;
import com.mepekena.mepe_kena.ingredient.SubstitutionRepository;
import com.mepekena.mepe_kena.store.InventoryRepository;
import com.mepekena.mepe_kena.store.Product;
import com.mepekena.mepe_kena.store.StoreProduct;
import com.mepekena.mepe_kena.store.StoreProductRepository;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:recipe_db_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@Transactional
class RecipeDatabaseTest {

    @Autowired
    private RecipeRepository recipes;

    @Autowired
    private SubstitutionRepository substitutions;

    @Autowired
    private StoreProductRepository products;

    @Autowired
    private InventoryRepository inventory;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ApplicationContext context;

    @Test
    void seedsTheFourSampleRecipes() {
        assertThat(recipes.findAll())
                .extracting(Recipe::getTitle)
                .containsExactlyInAnyOrder("Marry Me Chicken", "Beef Bhuna", "Red Masoor Dal", "Palong Shak");
        assertThat(recipes.findAll()).allSatisfy(recipe -> {
            assertThat(recipe.getBaseServings()).isEqualTo(1);
            assertThat(recipe.getQuantities()).isNotEmpty();
            assertThat(recipe.getSteps()).isNotEmpty();
        });
    }

    @Test
    void scalesQuantitiesFromOneToTwoServings() {
        Recipe dal = recipes.findBySlug("red-masoor-dal").orElseThrow();
        RecipeQuantity lentils = dal.getQuantities().get(0);

        assertThat(lentils.getIngredient().getName()).isEqualTo("red lentils");
        assertThat(lentils.quantityFor(1)).isEqualByComparingTo("50");
        assertThat(lentils.quantityFor(2)).isEqualByComparingTo("100");
    }

    @Test
    void viewListsEveryRecipeForOneAndTwoServings() {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT servings, quantity FROM recipe_quantities_by_servings
                WHERE slug = 'beef-bhuna' AND ingredient = 'beef' ORDER BY servings
                """);

        assertThat(rows).hasSize(2);
        assertThat((BigDecimal) rows.get(0).get("quantity")).isEqualByComparingTo("200");
        assertThat((BigDecimal) rows.get(1).get("quantity")).isEqualByComparingTo("400");
    }

    @Test
    void filtersRecipesByDietaryTag() {
        assertThat(recipes.findByDietaryTagsOrderByTitle(DietaryTag.VEGETARIAN))
                .extracting(Recipe::getTitle)
                .containsExactly("Palong Shak", "Red Masoor Dal");
    }

    @Test
    void offersCookingCreamWhileHeavyCreamIsOutOfStock() {
        StoreProduct heavyCream = products.findByIngredient_NameAndActiveTrueAndStore_OnlineTrue("heavy cream").get(0);

        assertThat(inventory.findByProduct_Id(heavyCream.getId()).orElseThrow().getStockUnits()).isZero();
        assertThat(substitutions.findByIngredient_Name("heavy cream"))
                .extracting(s -> s.getSubstitute().getName())
                .containsExactly("cooking cream");
    }

    @Test
    void convertsDatabaseProductsForThePurchaseStrategies() {
        Product lentils = products.findByIngredient_NameAndActiveTrueAndStore_OnlineTrue("red lentils").stream()
                .map(StoreProduct::toProduct)
                .filter(p -> p.packSize() == 500)
                .findFirst().orElseThrow();

        assertThat(lentils.store()).isEqualTo("FreshMart");
        assertThat(lentils.price()).isEqualByComparingTo("75.00");
    }

    @Test
    void connectionPoolIsASingleton() {
        DataSource first = context.getBean(DataSource.class);
        DataSource second = context.getBean(DataSource.class);

        assertThat(first).isSameAs(second);
        assertThat(context.getBeansOfType(DataSource.class)).hasSize(1);
        assertThat(((HikariDataSource) first).getPoolName()).isEqualTo(ConnectionPoolManager.POOL_NAME);
    }
}
