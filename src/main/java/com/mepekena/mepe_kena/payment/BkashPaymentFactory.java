package com.mepekena.mepe_kena.payment;

import org.springframework.stereotype.Component;

@Component
public final class BkashPaymentFactory extends PaymentFactory {
    public BkashPaymentFactory() {
        super(PaymentType.BKASH);
    }

    @Override
    public PaymentMethod createPaymentMethod() {
        return new BkashPayment();
    }
}
