package com.mepekena.mepe_kena.store;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    Optional<Inventory> findByProduct_Id(Long productId);

    // The database checks availability and decrements in one write, even for competing carts.
    @Modifying
    @Query(value = """
            UPDATE inventory SET stock_units = stock_units - :units, updated_at = CURRENT_TIMESTAMP
            WHERE product_id = :product AND stock_units >= :units AND :units > 0
            """, nativeQuery = true)
    int reserve(@Param("product") long productId, @Param("units") int units);
}
