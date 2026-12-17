package com.mepekena.mepe_kena.recipe;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.mepekena.mepe_kena.ingredient.Ingredient;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** How much of one ingredient a recipe needs for its base servings. Table: recipe_quantities. */
@Entity
@Table(name = "recipe_quantities")
public class RecipeQuantity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipe_id", nullable = false)
    private Recipe recipe;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ingredient_id", nullable = false)
    private Ingredient ingredient;

    @Column(nullable = false, precision = 10, scale = 3)
    private BigDecimal quantity;

    /** g, ml, tsp, tbsp, cup, piece, clove or pinch. */
    @Column(nullable = false, length = 10)
    private String unit;

    @Column(length = 100)
    private String preparation;

    @Column(name = "is_optional", nullable = false)
    private boolean optional;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected RecipeQuantity() {
    }

    public RecipeQuantity(Recipe recipe, Ingredient ingredient, BigDecimal quantity, String unit,
                          String preparation, boolean optional, int sortOrder) {
        this.recipe = recipe;
        this.ingredient = ingredient;
        this.quantity = quantity;
        this.unit = unit;
        this.preparation = preparation;
        this.optional = optional;
        this.sortOrder = sortOrder;
    }

    /** The quantity needed for {@code servings} people, scaled from the base servings. */
    public BigDecimal quantityFor(int servings) {
        if (servings <= 0) {
            throw new IllegalArgumentException("Servings must be more than 0");
        }
        return quantity.multiply(BigDecimal.valueOf(servings))
                .divide(BigDecimal.valueOf(recipe.getBaseServings()), 3, RoundingMode.HALF_UP)
                .stripTrailingZeros();
    }

    public Long getId() {
        return id;
    }

    public Recipe getRecipe() {
        return recipe;
    }

    public Ingredient getIngredient() {
        return ingredient;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public String getUnit() {
        return unit;
    }

    public String getPreparation() {
        return preparation;
    }

    public boolean isOptional() {
        return optional;
    }

    public int getSortOrder() {
        return sortOrder;
    }
}
