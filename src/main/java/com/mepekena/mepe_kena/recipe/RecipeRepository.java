package com.mepekena.mepe_kena.recipe;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RecipeRepository extends JpaRepository<Recipe, Long> {

    Optional<Recipe> findBySlug(String slug);

    List<Recipe> findByCuisineIgnoreCaseOrderByTitle(String cuisine);

    List<Recipe> findByDietaryTagsOrderByTitle(DietaryTag tag);

    List<Recipe> findByTitleContainingIgnoreCaseOrderByTitle(String text);
}
