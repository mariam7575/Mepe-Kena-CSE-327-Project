package com.mepekena.mepe_kena.ingredient;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SubstitutionRepository extends JpaRepository<Substitution, Long> {

    List<Substitution> findByIngredient_Name(String ingredientName);
}
