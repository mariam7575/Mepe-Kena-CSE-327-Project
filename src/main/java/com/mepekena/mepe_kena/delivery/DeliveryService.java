package com.mepekena.mepe_kena.delivery;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
class DeliveryService {
    record Change(String status, String previousEventId, Double lat, Double lng) {}
    record Update(String eventId, String status, OffsetDateTime at, Double lat, Double lng) {}
    record Order(String id, String recipe, String address, BigDecimal total, List<Update> history) {
        Update latest() { return history.getLast(); }
    }
    record Changed(long owner, Order order) {}

    private enum Stage {
        PLACED("Placed"), CONFIRMED("Confirmed"), PACKING("Preparing"),
        OUT_FOR_DELIVERY("Dispatched"), DELIVERED("Delivered"), CANCELLED("Cancelled");

        final String label;
        Stage(String label) { this.label = label; }

        private static final Map<Stage, Set<Stage>> TRANSITIONS = Map.of(
                PLACED, Set.of(CONFIRMED, CANCELLED),
                CONFIRMED, Set.of(PACKING, CANCELLED),
                PACKING, Set.of(OUT_FOR_DELIVERY, CANCELLED),
                OUT_FOR_DELIVERY, Set.of(DELIVERED, OUT_FOR_DELIVERY));

        boolean allows(Stage next) {
            return next != null && TRANSITIONS.getOrDefault(this, Set.of()).contains(next);
        }
    }

    private final JdbcTemplate db;
    private final ApplicationEventPublisher events;

    DeliveryService(JdbcTemplate db, ApplicationEventPublisher events) {
        this.db = db;
        this.events = events;
    }

    List<Order> list(Long owner) {
        return owner == null ? read("") : read(" WHERE o.user_id = ?", owner);
    }

    private List<Order> read(String filter, Object... args) {
        String sql = """
                SELECT o.id, o.delivery_address, o.total, o.created_at, o.updated_at, o.status,
                       COALESCE(o.recipe_name, (SELECT MIN(i.product_name) FROM order_items i WHERE i.order_id=o.id)) AS product,
                       h.id AS event_id, h.status AS stage, h.changed_at, h.latitude, h.longitude
                FROM orders o LEFT JOIN order_status_history h ON h.order_id=o.id
                """ + filter + " ORDER BY o.id DESC, h.id";
        return db.query(sql, rs -> {
            List<Order> orders = new ArrayList<>();
            while (rs.next()) {
                String id = rs.getString("id");
                if (orders.isEmpty() || !orders.getLast().id().equals(id)) {
                    List<Update> history = new ArrayList<>();
                    history.add(new Update("placed-" + id, "Placed", rs.getObject("created_at", OffsetDateTime.class), null, null));
                    String product = rs.getString("product");
                    orders.add(new Order(id, product == null ? "Grocery order" : product,
                            rs.getString("delivery_address"), rs.getBigDecimal("total"), history));
                }
                List<Update> history = orders.getLast().history();
                if (rs.getString("event_id") != null) {
                    history.add(new Update(rs.getString("event_id"), Stage.valueOf(rs.getString("stage")).label,
                            rs.getObject("changed_at", OffsetDateTime.class),
                            rs.getObject("latitude", Double.class), rs.getObject("longitude", Double.class)));
                } else if (!"PLACED".equals(rs.getString("status"))) {
                    history.add(new Update("initial-" + id, Stage.valueOf(rs.getString("status")).label,
                            rs.getObject("updated_at", OffsetDateTime.class), null, null));
                }
            }
            return orders;
        }, args);
    }

    @Transactional
    Order change(long id, Change request) {
        var owners = db.queryForList("SELECT user_id FROM orders WHERE id=? FOR UPDATE", Long.class, id);
        if (owners.isEmpty()) throw new ResponseStatusException(NOT_FOUND);
        Update previous = read(" WHERE o.id=?", id).getFirst().latest();
        if (!previous.eventId().equals(request.previousEventId()))
            throw new ResponseStatusException(CONFLICT, "Order changed. Refresh before saving.");
        Stage current = stage(previous.status());
        Stage next = stage(request.status());
        Double lat = request.lat(), lng = request.lng();
        if (!current.allows(next) || (lat == null) != (lng == null)
                || (lat != null && (!(Math.abs(lat) <= 90 && Math.abs(lng) <= 180) || next != Stage.OUT_FOR_DELIVERY))
                || (current == next && (lat == null || (lat.equals(previous.lat()) && lng.equals(previous.lng())))))
            throw new ResponseStatusException(BAD_REQUEST, "Invalid status or courier location");

        OffsetDateTime now = OffsetDateTime.now();
        db.update("UPDATE orders SET status=?, updated_at=? WHERE id=?", next.name(), now, id);
        db.update("INSERT INTO order_status_history(order_id,status,changed_at,latitude,longitude) VALUES (?,?,?,?,?)",
                id, next.name(), now, lat, lng);
        Order saved = read(" WHERE o.id=?", id).getFirst();
        events.publishEvent(new Changed(owners.getFirst(), saved));
        return saved;
    }

    private Stage stage(String label) {
        return Arrays.stream(Stage.values()).filter(s -> s.label.equals(label)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Unknown delivery status"));
    }
}
