package com.mepekena.mepe_kena.order;

/**
 * Values of orders.status. A new order starts as PLACED; after that Abidjan's
 * DeliveryService moves it forward and tells the observers.
 */
public enum OrderStatus {
    PLACED, CONFIRMED, PACKING, OUT_FOR_DELIVERY, DELIVERED, CANCELLED
}
