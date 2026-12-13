package com.mepekena.mepe_kena.store;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StoreProductRepository extends JpaRepository<StoreProduct, Long> {

    /** Active products for an ingredient, from stores that are online. */
    List<StoreProduct> findByIngredient_NameAndActiveTrueAndStore_OnlineTrue(String ingredientName);

    List<StoreProduct> findByStore_CodeOrderByName(String storeCode);
}
