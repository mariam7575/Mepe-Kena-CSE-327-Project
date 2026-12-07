package com.mepekena.mepe_kena.store;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DailyBazarAdapterTest {

    private final StoreGateway store = new DailyBazarAdapter();

    @Test
    void convertsKgToGramsAndPaisaToTaka() {
        List<Product> results = store.search("chicken");

        assertEquals(1, results.size());
        Product chicken = results.get(0);
        assertEquals("DailyBazar", chicken.store());
        assertEquals("Chicken (loose)", chicken.name());
        assertEquals("chicken", chicken.ingredient());
        assertEquals(100.0, chicken.packSize());
        assertEquals("g", chicken.unit());
        assertEquals(new BigDecimal("32.00"), chicken.price());
        assertTrue(chicken.soldLoose());
    }

    @Test
    void packItemsAreNotSoldLoose() {
        Product rice = store.search("Basmati Rice").get(0);

        assertEquals(1000.0, rice.packSize());
        assertEquals(new BigDecimal("150.00"), rice.price());
        assertFalse(rice.soldLoose());
    }

    @Test
    void unknownIngredientReturnsEmptyList() {
        assertTrue(store.search("pizza").isEmpty());
    }
}
