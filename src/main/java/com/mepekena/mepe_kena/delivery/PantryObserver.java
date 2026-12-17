package com.mepekena.mepe_kena.delivery;

import java.util.List;

import com.mepekena.mepe_kena.cart.PantryShelf;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * OBSERVER PATTERN: a second observer of DeliveryService (Member B).
 *
 * A recipe may need half a teaspoon of turmeric, but the shop sells a 100 g
 * pack. Once an order is Delivered, every ingredient that came in whole packs
 * is added to the customer's pantry, so the next recipe that needs it doesn't
 * buy it again. Loose items are bought to the exact weight, so nothing is left.
 *
 * Added without changing DeliveryService: that is the point of the pattern.
 */
@Component
class PantryObserver {

    private final JdbcTemplate db;
    private final PantryShelf pantry;

    PantryObserver(JdbcTemplate db, PantryShelf pantry) {
        this.db = db;
        this.pantry = pantry;
    }

    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    void restock(DeliveryService.Changed event) {
        if (!"Delivered".equals(event.order().latest().status())) {
            return;
        }
        List<String> leftovers = db.queryForList("""
                SELECT DISTINCT ingredient FROM order_items
                WHERE order_id = ? AND unit = 'pack' AND ingredient IS NOT NULL""",
                String.class, Long.parseLong(event.order().id()));
        pantry.stockUp(event.owner(), leftovers);
    }
}
