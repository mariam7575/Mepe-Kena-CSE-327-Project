package com.mepekena.mepe_kena.order;

import com.mepekena.mepe_kena.account.SignedInAccount;
import com.mepekena.mepe_kena.payment.PaymentType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * POST /api/checkout  place an order from the signed-in customer's cart.
 *
 * Viewing and tracking orders (/api/orders, /api/admin/orders) is Abidjan's
 * DeliveryController.
 */
@RestController
class OrderController {

    private final OrderService orders;

    OrderController(OrderService orders) {
        this.orders = orders;
    }

    record CheckoutRequest(@NotNull Long addressId, @NotNull PaymentType paymentMethod) {
    }

    @PostMapping("/api/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    PlacedOrder checkout(@AuthenticationPrincipal SignedInAccount account, @Valid @RequestBody CheckoutRequest request) {
        return orders.placeOrder(account.id(), request.addressId(), request.paymentMethod());
    }
}
