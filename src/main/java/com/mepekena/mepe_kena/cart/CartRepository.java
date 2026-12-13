package com.mepekena.mepe_kena.cart;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

interface CartRepository extends JpaRepository<Cart, Long> {
    @EntityGraph(attributePaths = {"items", "pantryExclusions"})
    Optional<Cart> findByUserId(long userId);
}
