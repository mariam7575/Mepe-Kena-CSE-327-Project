package com.mepekena.mepe_kena.order;

import java.math.BigDecimal;

/** What the website gets back after checkout. Tracking is then read from /api/orders. */
public record PlacedOrder(String id, String recipe, BigDecimal subtotal, BigDecimal deliveryFee, BigDecimal total,
                          String paymentMethod, String paymentStatus) {

    static PlacedOrder from(CustomerOrder order) {
        return new PlacedOrder(order.getId().toString(), order.getRecipeName(), order.getSubtotal(),
                order.getDeliveryFee(), order.getTotal(), order.getPayment().getMethod().name(),
                order.getPayment().getStatus());
    }
}
