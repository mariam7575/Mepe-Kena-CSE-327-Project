package com.mepekena.mepe_kena.payment;

import org.springframework.stereotype.Component;

@Component
public final class CardPaymentFactory extends PaymentFactory {
    public CardPaymentFactory() {
        super(PaymentType.CARD);
    }

    @Override
    public PaymentMethod createPaymentMethod() {
        return new CardPayment();
    }
}
