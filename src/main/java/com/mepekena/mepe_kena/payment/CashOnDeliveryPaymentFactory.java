package com.mepekena.mepe_kena.payment;

import org.springframework.stereotype.Component;

@Component
public final class CashOnDeliveryPaymentFactory extends PaymentFactory {
    public CashOnDeliveryPaymentFactory() {
        super(PaymentType.CASH_ON_DELIVERY);
    }

    @Override
    public PaymentMethod createPaymentMethod() {
        return new CashOnDeliveryPayment();
    }
}
