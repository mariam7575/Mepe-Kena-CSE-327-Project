package com.mepekena.mepe_kena.delivery;

import java.io.IOException;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Component
class DeliveryStream {
    private record Subscription(long owner, SseEmitter emitter) {}
    private final CopyOnWriteArrayList<Subscription> clients = new CopyOnWriteArrayList<>();

    SseEmitter subscribe(long owner) {
        var emitter = new SseEmitter(120_000L);
        var client = new Subscription(owner, emitter);
        Runnable remove = () -> clients.remove(client);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(error -> remove.run());
        clients.add(client);
        send(client, SseEmitter.event().comment("connected"));
        return emitter;
    }

    // Spring's default phase is AFTER_COMMIT. Never stream rolled-back changes.
    @TransactionalEventListener
    void broadcast(DeliveryService.Changed event) {
        for (var client : clients) {
            if (client.owner() == event.owner()) {
                send(client, SseEmitter.event().id(event.order().latest().eventId()).data(event.order()));
            }
        }
    }

    private void send(Subscription client, SseEmitter.SseEventBuilder message) {
        try {
            client.emitter().send(message);
        } catch (IOException | IllegalStateException disconnected) {
            clients.remove(client);
        }
    }
}
