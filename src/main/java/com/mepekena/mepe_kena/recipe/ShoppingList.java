package com.mepekena.mepe_kena.recipe;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

import com.mepekena.mepe_kena.ingredient.Ingredient;
import com.mepekena.mepe_kena.ingredient.PurchaseType;
import com.mepekena.mepe_kena.ingredient.SubstitutionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Turns a recipe into what has to be bought: kitchen measures (tsp, clove,
 * pinch...) become the grams or millilitres that shops sell in.
 */
@Service
@Transactional(readOnly = true)
public class ShoppingList {

    private static final BigDecimal ML_PER_TSP = new BigDecimal("5");
    private static final BigDecimal TSP_PER_TBSP = new BigDecimal("3");
    private static final BigDecimal TSP_PER_CUP = new BigDecimal("48");
    private static final BigDecimal TSP_PER_PINCH = new BigDecimal("0.0625");

    private final RecipeRepository recipes;
    private final SubstitutionRepository substitutions;

    public ShoppingList(RecipeRepository recipes, SubstitutionRepository substitutions) {
        this.recipes = recipes;
        this.substitutions = substitutions;
    }

    /** Everything to buy for {@code servings} people, or empty if there is no such recipe. */
    public Optional<Basket> forRecipe(String slug, int servings) {
        return recipes.findBySlug(slug).map(recipe -> new Basket(recipe.getTitle(), servings,
                recipe.getQuantities().stream()
                        .filter(q -> q.getIngredient().getPurchaseType() != PurchaseType.NOT_SOLD)
                        .map(q -> toNeed(q, servings))
                        .flatMap(Optional::stream)
                        .toList()));
    }

    private Optional<Need> toNeed(RecipeQuantity quantity, int servings) {
        Ingredient ingredient = quantity.getIngredient();
        return toRetailAmount(ingredient, quantity.quantityFor(servings), quantity.getUnit())
                .map(amount -> new Need(ingredient.getName(), amount, ingredient.getRetailUnit(),
                        substitutions.findByIngredient_Name(ingredient.getName()).stream()
                                .map(s -> new Alternative(s.getSubstitute().getName(), s.getRatio(), s.getNote()))
                                .toList()));
    }

    /** Converts e.g. "2 cloves garlic" to "10 g", or "1 tbsp oil" to "15 ml". Empty if it can't be converted. */
    static Optional<BigDecimal> toRetailAmount(Ingredient ingredient, BigDecimal amount, String unit) {
        boolean sellsByVolume = "ml".equals(ingredient.getRetailUnit());
        BigDecimal result = switch (unit) {
            case "g", "ml" -> amount;
            case "tsp" -> spoons(ingredient, amount, sellsByVolume);
            case "tbsp" -> spoons(ingredient, amount.multiply(TSP_PER_TBSP), sellsByVolume);
            case "cup" -> spoons(ingredient, amount.multiply(TSP_PER_CUP), sellsByVolume);
            case "pinch" -> spoons(ingredient, amount.multiply(TSP_PER_PINCH), sellsByVolume);
            case "piece", "clove" -> ingredient.getGramsPerPiece() == null ? null
                    : amount.multiply(ingredient.getGramsPerPiece());
            default -> null;
        };
        return Optional.ofNullable(result)
                .filter(r -> r.signum() > 0)
                .map(r -> r.setScale(3, RoundingMode.UP));
    }

    private static BigDecimal spoons(Ingredient ingredient, BigDecimal teaspoons, boolean sellsByVolume) {
        if (sellsByVolume) {
            return teaspoons.multiply(ML_PER_TSP);
        }
        return ingredient.getGramsPerTsp() == null ? null : teaspoons.multiply(ingredient.getGramsPerTsp());
    }

    public record Basket(String recipeTitle, int servings, List<Need> needs) {
    }

    /** How much of one ingredient to buy, plus what could replace it if it is out of stock. */
    public record Need(String ingredient, BigDecimal quantity, String unit, List<Alternative> alternatives) {
    }

    /** {@code ratio}: amount of substitute per 1 unit of the original. {@code note}: cooking tip shown to the customer. */
    public record Alternative(String ingredient, BigDecimal ratio, String note) {
    }
}
