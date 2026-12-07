package com.mepekena.mepe_kena.payment;

import java.math.BigDecimal;

public interface PaymentMethod {
    String displayName();

    PaymentResult pay(BigDecimal amount);
}
