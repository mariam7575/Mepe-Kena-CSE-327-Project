package com.mepekena.mepe_kena.payment;

public abstract class PaymentFactory {
    private final PaymentType type;

    protected PaymentFactory(PaymentType type) {
        this.type = type;
    }

    public final PaymentType type() {
        return type;
    }

    public abstract PaymentMethod createPaymentMethod();
}
