package com.mepekena.mepe_kena.payment;

import java.math.BigDecimal;
import java.util.concurrent.ThreadLocalRandom;

public class BkashPayment implements PaymentMethod {
    @Override
    public String displayName() {
        return "bKash";
    }

    @Override
    public PaymentResult pay(BigDecimal amount) {
        int referenceNumber = ThreadLocalRandom.current().nextInt(10_000, 100_000);
        return new PaymentResult(true, "PAID", "BK-" + referenceNumber);
    }
}
