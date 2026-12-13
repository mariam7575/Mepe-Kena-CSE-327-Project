package com.mepekena.mepe_kena.cart;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

interface PantryRepository extends JpaRepository<PantryItem, Long> {
    List<PantryItem> findAllByUserIdOrderByIngredient(long userId);

    boolean existsByUserIdAndIngredient(long userId, String ingredient);

    long deleteByIdAndUserId(long id, long userId);
}
