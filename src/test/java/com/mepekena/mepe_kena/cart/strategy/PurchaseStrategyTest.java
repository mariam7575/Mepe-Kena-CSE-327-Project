package com.mepekena.mepe_kena.cart.strategy;

import java.math.BigDecimal;

import com.mepekena.mepe_kena.cart.CartItem;
import com.mepekena.mepe_kena.store.Product;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PurchaseStrategyTest {

    private static final Product OIL_250 = new Product(
            "FreshMart", "Mustard Oil 250ml", "mustard oil", 250, "ml", new BigDecimal("120.00"), false);
    private static final Product CHICKEN = new Product(
            "DailyBazar", "Chicken (loose)", "chicken", 100, "g", new BigDecimal("32.00"), true);
    private static final Product ONION = new Product(
            "FreshMart", "Onion (loose)", "onion", 100, "g", new BigDecimal("6.00"), true);

    private final PurchaseStrategy smallestPacket = new SmallestPacketStrategy();
    private final PurchaseStrategy exactWeight = new ExactWeightStrategy();

    @Test
    void fifteenMlOfOilBuysOneBottle() {
        CartItem item = smallestPacket.buy(OIL_250, 15);

        assertEquals(1, item.quantity());
        assertEquals("pack", item.unit());
        assertEquals(new BigDecimal("120.00"), item.price());
        assertEquals("Smallest packet", item.rule());
    }

    @Test
    void threeHundredMlOfOilBuysTwoBottles() {
        CartItem item = smallestPacket.buy(OIL_250, 300);

        assertEquals(2, item.quantity());
        assertEquals("packs", item.unit());
        assertEquals(new BigDecimal("240.00"), item.price());
    }

    @Test
    void twoHundredGramsOfChickenIsExactWeight() {
        CartItem item = exactWeight.buy(CHICKEN, 200);

        assertEquals(200, item.quantity());
        assertEquals("g", item.unit());
        assertEquals(new BigDecimal("64.00"), item.price());
        assertEquals("Exact weight", item.rule());
    }

    @Test
    void oneHundredFiftyGramsOfOnionIsExactWeight() {
        CartItem item = exactWeight.buy(ONION, 150);

        assertEquals(150, item.quantity());
        assertEquals(new BigDecimal("9.00"), item.price());
    }

    @Test
    void zeroOrNegativeQuantityIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> smallestPacket.buy(OIL_250, 0));
        assertThrows(IllegalArgumentException.class, () -> exactWeight.buy(CHICKEN, -5));
    }
}