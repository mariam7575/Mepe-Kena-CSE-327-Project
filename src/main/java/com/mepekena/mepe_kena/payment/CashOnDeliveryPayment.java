package com.mepekena.mepe_kena.payment;

import java.math.BigDecimal;

public class CashOnDeliveryPayment implements PaymentMethod {
    @Override
    public String displayName() {
        return "Cash on delivery";
    }

    @Override
    public PaymentResult pay(BigDecimal amount) {
        return new PaymentResult(true, "PENDING", "COD");
    }
}
