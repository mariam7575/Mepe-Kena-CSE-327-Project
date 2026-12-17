package com.mepekena.mepe_kena.delivery;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class NotificationObserver {
    private final JdbcTemplate db;
    NotificationObserver(JdbcTemplate db) { this.db = db; }

    // Persist the alert atomically with the status. Event ID is the unique key.
    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    void record(DeliveryService.Changed event) {
        var update = event.order().latest();
        db.update("INSERT INTO notifications(event_id,user_id,message) VALUES (?,?,?)",
                Long.parseLong(update.eventId()), event.owner(),
                "Order #" + event.order().id() + " · " + update.status());
    }
}
