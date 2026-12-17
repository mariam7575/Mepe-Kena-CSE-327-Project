package com.mepekena.mepe_kena.store;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StoreProductRepository extends JpaRepository<StoreProduct, Long> {

    /** Active products for an ingredient, from stores that are online. */
    List<StoreProduct> findByIngredient_NameAndActiveTrueAndStore_OnlineTrue(String ingredientName);

    List<StoreProduct> findByStore_CodeOrderByName(String storeCode);

    /** Every active product for an ingredient, whatever its stock (used to show a usual price). */
    List<StoreProduct> findByIngredient_NameAndActiveTrue(String ingredientName);

    /** One product of an online store, looked up by the store's name and the product's name. */
    Optional<StoreProduct> findByStore_NameAndNameAndActiveTrueAndStore_OnlineTrue(String storeName, String name);

    List<StoreProduct> findAllByOrderByStore_NameAscNameAsc();
}
