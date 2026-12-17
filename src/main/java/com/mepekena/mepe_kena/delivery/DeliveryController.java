package com.mepekena.mepe_kena.delivery;

import java.util.List;
import com.mepekena.mepe_kena.account.SignedInAccount;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
class DeliveryController {
    private final DeliveryService service;
    private final DeliveryStream stream;

    DeliveryController(DeliveryService service, DeliveryStream stream) {
        this.service = service;
        this.stream = stream;
    }

    @GetMapping("/api/orders")
    List<DeliveryService.Order> mine(@AuthenticationPrincipal SignedInAccount user) {
        return service.list(user.id());
    }

    @GetMapping(value = "/api/orders/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    SseEmitter events(@AuthenticationPrincipal SignedInAccount user) {
        return stream.subscribe(user.id());
    }

    @GetMapping("/api/admin/orders")
    List<DeliveryService.Order> all() {
        return service.list(null);
    }

    @PatchMapping("/api/admin/orders/{id}/status")
    DeliveryService.Order change(@PathVariable long id, @RequestBody DeliveryService.Change change) {
        return service.change(id, change);
    }
}
