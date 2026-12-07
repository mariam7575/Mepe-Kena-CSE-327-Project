package com.mepekena.mepe_kena.store;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FreshMartAdapterTest {

    private final StoreGateway store = new FreshMartAdapter();

    @Test
    void findsBothMustardOilSizesIgnoringCase() {
        List<Product> results = store.search("Mustard Oil");

        assertEquals(2, results.size());
        assertTrue(results.stream().allMatch(p -> p.store().equals("FreshMart")));
        assertTrue(results.stream().allMatch(p -> p.ingredient().equals("mustard oil")));
    }

    @Test
    void convertsTakaToTwoDecimalPrice() {
        Product oil = store.search("mustard oil").stream()
                .filter(p -> p.packSize() == 250)
                .findFirst()
                .orElseThrow();

        assertEquals("Mustard Oil 250ml", oil.name());
        assertEquals("ml", oil.unit());
        assertEquals(new BigDecimal("120.00"), oil.price());
        assertFalse(oil.soldLoose());
    }

    @Test
    void looseOnionIsSoldByWeight() {
        Product onion = store.search("onion").get(0);

        assertEquals(100.0, onion.packSize());
        assertEquals("g", onion.unit());
        assertEquals(new BigDecimal("6.00"), onion.price());
        assertTrue(onion.soldLoose());
    }

    @Test
    void unknownIngredientReturnsEmptyList() {
        assertTrue(store.search("pizza").isEmpty());
    }
}
