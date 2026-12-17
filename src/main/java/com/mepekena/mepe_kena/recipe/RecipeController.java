package com.mepekena.mepe_kena.recipe;

import java.util.List;

import com.mepekena.mepe_kena.recipe.RecipeService.RecipeDetail;
import com.mepekena.mepe_kena.recipe.RecipeService.RecipeSummary;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Public recipe API (no sign-in needed).
 * GET /api/recipes?q=chicken&tag=VEGETARIAN&cuisine=Bangladeshi  -> list
 * GET /api/recipes/cuisines                  -> ["Bangladeshi", "Indian", ...]
 * GET /api/recipes/beef-bhuna?servings=2     -> one recipe scaled to 2 servings
 */
@RestController
@RequestMapping("/api/recipes")
class RecipeController {

    private final RecipeService recipes;

    RecipeController(RecipeService recipes) {
        this.recipes = recipes;
    }

    @GetMapping
    List<RecipeSummary> list(@RequestParam(required = false) String q,
                             @RequestParam(required = false) DietaryTag tag,
                             @RequestParam(required = false) String cuisine) {
        return recipes.search(q, tag, cuisine);
    }

    @GetMapping("/cuisines")
    List<String> cuisines() {
        return recipes.cuisines();
    }

    @GetMapping("/{slug}")
    RecipeDetail detail(@PathVariable String slug, @RequestParam(defaultValue = "1") int servings) {
        try {
            return recipes.find(slug, servings)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipe not found"));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }
}
