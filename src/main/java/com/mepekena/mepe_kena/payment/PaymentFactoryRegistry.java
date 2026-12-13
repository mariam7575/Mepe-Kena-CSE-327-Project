package com.mepekena.mepe_kena.payment;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

@Component
public class PaymentFactoryRegistry {
    private final Map<PaymentType, PaymentFactory> factories;

    public PaymentFactoryRegistry(List<PaymentFactory> factories) {
        this.factories = factories.stream()
                .collect(Collectors.toUnmodifiableMap(PaymentFactory::type, Function.identity()));
    }

    public PaymentFactory forType(PaymentType type) {
        return Optional.ofNullable(factories.get(type))
                .orElseThrow(() -> new IllegalArgumentException("No payment factory registered for " + type));
    }
}
