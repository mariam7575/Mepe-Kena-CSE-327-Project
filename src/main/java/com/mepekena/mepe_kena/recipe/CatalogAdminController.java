package com.mepekena.mepe_kena.recipe;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.mepekena.mepe_kena.ingredient.Ingredient;
import com.mepekena.mepe_kena.ingredient.IngredientCategory;
import com.mepekena.mepe_kena.ingredient.IngredientRepository;
import com.mepekena.mepe_kena.ingredient.PurchaseType;
import com.mepekena.mepe_kena.recipe.RecipeService.RecipeSummary;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Admin management of the recipe catalog (Member B). Only ADMIN accounts reach
 * /api/admin/** (see AccountSecurity).
 *
 * GET    /api/admin/ingredients         list every ingredient
 * POST   /api/admin/ingredients         add one
 * PUT    /api/admin/ingredients/{id}    edit one (not its name)
 * GET    /api/admin/recipes             list every recipe
 * GET    /api/admin/recipes/{slug}      one recipe as an editable form (base quantities)
 * POST   /api/admin/recipes             add a recipe with its ingredients and steps
 * PUT    /api/admin/recipes/{slug}      replace a recipe's details, ingredients and steps
 * DELETE /api/admin/recipes/{slug}      remove a recipe (its lines, steps and tags go with it)
 */
@RestController
@RequestMapping("/api/admin")
class CatalogAdminController {

    private final RecipeRepository recipes;
    private final IngredientRepository ingredients;
    private final RecipeService recipeService;

    CatalogAdminController(RecipeRepository recipes, IngredientRepository ingredients, RecipeService recipeService) {
        this.recipes = recipes;
        this.ingredients = ingredients;
        this.recipeService = recipeService;
    }

    // ---------- ingredients ----------

    record IngredientForm(
            @NotBlank @Size(max = 100) String name,
            @NotNull IngredientCategory category,
            @NotNull PurchaseType purchaseType,
            @NotNull @Pattern(regexp = "g|ml") String retailUnit,
            @DecimalMin("0.001") @Digits(integer = 5, fraction = 3) BigDecimal gramsPerTsp,
            @DecimalMin("0.001") @Digits(integer = 5, fraction = 3) BigDecimal gramsPerPiece,
            boolean commonStaple) {
    }

    record IngredientRow(long id, String name, IngredientCategory category, PurchaseType purchaseType,
                         String retailUnit, BigDecimal gramsPerTsp, BigDecimal gramsPerPiece, boolean commonStaple) {
        static IngredientRow from(Ingredient i) {
            return new IngredientRow(i.getId(), i.getName(), i.getCategory(), i.getPurchaseType(), i.getRetailUnit(),
                    i.getGramsPerTsp(), i.getGramsPerPiece(), i.isCommonStaple());
        }
    }

    @GetMapping("/ingredients")
    @Transactional(readOnly = true)
    List<IngredientRow> ingredients() {
        return ingredients.findAll(Sort.by("name")).stream().map(IngredientRow::from).toList();
    }

    @PostMapping("/ingredients")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    IngredientRow addIngredient(@Valid @RequestBody IngredientForm form) {
        String name = form.name().trim().toLowerCase(Locale.ROOT);
        if (ingredients.findByName(name).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "There is already an ingredient called " + name + ".");
        }
        Ingredient ingredient = new Ingredient(name, form.category(), form.purchaseType(), form.retailUnit());
        apply(ingredient, form);
        return IngredientRow.from(ingredients.saveAndFlush(ingredient));
    }

    @PutMapping("/ingredients/{id}")
    @Transactional
    IngredientRow editIngredient(@PathVariable long id, @Valid @RequestBody IngredientForm form) {
        Ingredient ingredient = ingredients.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ingredient not found."));
        apply(ingredient, form);
        return IngredientRow.from(ingredient);
    }

    private static void apply(Ingredient ingredient, IngredientForm form) {
        ingredient.update(form.category(), form.purchaseType(), form.retailUnit(),
                form.gramsPerTsp(), form.gramsPerPiece(), form.commonStaple());
    }

    // ---------- recipes ----------

    record RecipeForm(
            @NotBlank @Size(max = 100) @Pattern(regexp = "[a-z0-9]+(-[a-z0-9]+)*",
                    message = "use lower-case letters, numbers and dashes") String slug,
            @NotBlank @Size(max = 150) String title,
            @NotBlank @Size(max = 50) String cuisine,
            @NotBlank @Size(max = 500) String description,
            @Min(0) @Max(1440) int prepMinutes,
            @Min(0) @Max(1440) int cookMinutes,
            @Min(RecipeService.MIN_SERVINGS) @Max(RecipeService.MAX_SERVINGS) int baseServings,
            @NotNull Set<DietaryTag> dietaryTags,
            @NotNull @Size(min = 1, max = 50) List<@NotNull @Valid Line> ingredients,
            @NotNull @Size(min = 1, max = 30) List<@NotBlank @Size(max = 1000) String> steps) {

        record Line(
                @NotBlank @Size(max = 100) String ingredient,
                @NotNull @DecimalMin("0.001") @Digits(integer = 7, fraction = 3) BigDecimal quantity,
                @NotNull @Pattern(regexp = "g|ml|tsp|tbsp|cup|piece|clove|pinch") String unit,
                @Size(max = 100) String preparation,
                boolean optional) {
        }

        static RecipeForm from(Recipe r) {
            return new RecipeForm(r.getSlug(), r.getTitle(), r.getCuisine(), r.getDescription(),
                    r.getPrepMinutes(), r.getCookMinutes(), r.getBaseServings(), Set.copyOf(r.getDietaryTags()),
                    r.getQuantities().stream().map(q -> new Line(q.getIngredient().getName(),
                            q.getQuantity().stripTrailingZeros(), q.getUnit(), q.getPreparation(), q.isOptional())).toList(),
                    r.getSteps().stream().map(RecipeStep::getInstruction).toList());
        }
    }

    @GetMapping("/recipes")
    List<RecipeSummary> recipes() {
        return recipeService.search(null, null, null);
    }

    @GetMapping("/recipes/{slug}")
    @Transactional(readOnly = true)
    RecipeForm recipe(@PathVariable String slug) {
        return RecipeForm.from(required(slug));
    }

    @PostMapping("/recipes")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    RecipeForm addRecipe(@Valid @RequestBody RecipeForm form) {
        if (recipes.findBySlug(form.slug()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A recipe already uses the address " + form.slug() + ".");
        }
        Recipe recipe = recipes.save(new Recipe(form.slug(), form.title().trim(), form.cuisine().trim(),
                form.description().trim(), form.prepMinutes(), form.cookMinutes(), form.baseServings()));
        fill(recipe, form);
        return RecipeForm.from(recipe);
    }

    @PutMapping("/recipes/{slug}")
    @Transactional
    RecipeForm editRecipe(@PathVariable String slug, @Valid @RequestBody RecipeForm form) {
        Recipe recipe = required(slug);
        fill(recipe, form);
        return RecipeForm.from(recipe);
    }

    @DeleteMapping("/recipes/{slug}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    void deleteRecipe(@PathVariable String slug) {
        recipes.delete(required(slug));
    }

    private Recipe required(String slug) {
        return recipes.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipe not found."));
    }

    /** Copies the form into the recipe, replacing its tags, ingredient lines and steps. */
    private void fill(Recipe recipe, RecipeForm form) {
        recipe.update(form.title().trim(), form.cuisine().trim(), form.description().trim(),
                form.prepMinutes(), form.cookMinutes(), form.baseServings());
        recipe.getDietaryTags().clear();
        recipe.getDietaryTags().addAll(form.dietaryTags());

        // Delete the old lines and steps first: the new ones reuse the same
        // (recipe, ingredient) and (recipe, step number) unique keys.
        recipe.getQuantities().clear();
        recipe.getSteps().clear();
        recipes.flush();

        Set<String> seen = new HashSet<>();
        int order = 1;
        for (RecipeForm.Line line : form.ingredients()) {
            String name = line.ingredient().trim().toLowerCase(Locale.ROOT);
            if (!seen.add(name)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, name + " is listed twice.");
            }
            Ingredient ingredient = ingredients.findByName(name).orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Unknown ingredient: " + name + ". Add it to the ingredients first."));
            String preparation = line.preparation() == null || line.preparation().isBlank() ? null : line.preparation().trim();
            recipe.getQuantities().add(new RecipeQuantity(recipe, ingredient, line.quantity(), line.unit(),
                    preparation, line.optional(), order++));
        }
        int number = 1;
        for (String step : form.steps()) {
            recipe.getSteps().add(new RecipeStep(recipe, number++, step.trim()));
        }
    }
}
