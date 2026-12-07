package com.mepekena.mepe_kena.payment;

import org.springframework.stereotype.Component;

@Component
public class PaymentFactory {
    public PaymentMethod create(PaymentType type) {
        return switch (type) {
            case BKASH -> new BkashPayment();
            case CARD -> new CardPayment();
            case CASH_ON_DELIVERY -> new CashOnDeliveryPayment();
        };
    }
}
