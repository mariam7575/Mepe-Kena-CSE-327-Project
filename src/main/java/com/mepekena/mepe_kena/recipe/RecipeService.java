package com.mepekena.mepe_kena.recipe;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads recipes from the database and turns them into data the website can show. */
@Service
@Transactional(readOnly = true)
public class RecipeService {

    public static final int MIN_SERVINGS = 1;
    public static final int MAX_SERVINGS = 10;

    private final RecipeRepository recipes;

    public RecipeService(RecipeRepository recipes) {
        this.recipes = recipes;
    }

    /** All recipes, optionally filtered by a search word, a dietary tag and/or a cuisine. */
    public List<RecipeSummary> search(String text, DietaryTag tag, String cuisine) {
        String query = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        String wantedCuisine = cuisine == null ? "" : cuisine.trim();
        return recipes.findAll().stream()
                .filter(r -> tag == null || r.getDietaryTags().contains(tag))
                .filter(r -> wantedCuisine.isEmpty() || r.getCuisine().equalsIgnoreCase(wantedCuisine))
                .filter(r -> query.isEmpty() || matches(r, query))
                .sorted(Comparator.comparing(Recipe::getTitle))
                .map(RecipeSummary::from)
                .toList();
    }

    /** Every cuisine that has at least one recipe, A to Z (for the cuisine filter). */
    public List<String> cuisines() {
        return recipes.findAll().stream().map(Recipe::getCuisine).distinct().sorted().toList();
    }

    /** One recipe with its ingredient amounts scaled to {@code servings}. */
    public Optional<RecipeDetail> find(String slug, int servings) {
        if (servings < MIN_SERVINGS || servings > MAX_SERVINGS) {
            throw new IllegalArgumentException(
                    "Servings must be between " + MIN_SERVINGS + " and " + MAX_SERVINGS);
        }
        return recipes.findBySlug(slug).map(r -> RecipeDetail.from(r, servings));
    }

    private static boolean matches(Recipe recipe, String query) {
        return recipe.getTitle().toLowerCase(Locale.ROOT).contains(query)
                || recipe.getCuisine().toLowerCase(Locale.ROOT).contains(query)
                || recipe.getQuantities().stream()
                        .anyMatch(q -> q.getIngredient().getName().contains(query));
    }

    public record RecipeSummary(String slug, String title, String cuisine, String description,
                                int totalMinutes, List<DietaryTag> dietaryTags, int ingredientCount) {
        static RecipeSummary from(Recipe r) {
            return new RecipeSummary(r.getSlug(), r.getTitle(), r.getCuisine(), r.getDescription(),
                    r.getTotalMinutes(), sortedTags(r), r.getQuantities().size());
        }
    }

    public record RecipeDetail(String slug, String title, String cuisine, String description,
                               int prepMinutes, int cookMinutes, int baseServings, int servings,
                               List<DietaryTag> dietaryTags, List<IngredientLine> ingredients,
                               List<String> steps) {
        static RecipeDetail from(Recipe r, int servings) {
            return new RecipeDetail(r.getSlug(), r.getTitle(), r.getCuisine(), r.getDescription(),
                    r.getPrepMinutes(), r.getCookMinutes(), r.getBaseServings(), servings,
                    sortedTags(r),
                    r.getQuantities().stream().map(q -> IngredientLine.from(q, servings)).toList(),
                    r.getSteps().stream().map(RecipeStep::getInstruction).toList());
        }
    }

    public record IngredientLine(String name, BigDecimal quantity, String unit,
                                 String preparation, boolean optional) {
        static IngredientLine from(RecipeQuantity q, int servings) {
            return new IngredientLine(q.getIngredient().getName(), q.quantityFor(servings),
                    q.getUnit(), q.getPreparation(), q.isOptional());
        }
    }

    private static List<DietaryTag> sortedTags(Recipe r) {
        return r.getDietaryTags().stream().sorted().toList();
    }
}
