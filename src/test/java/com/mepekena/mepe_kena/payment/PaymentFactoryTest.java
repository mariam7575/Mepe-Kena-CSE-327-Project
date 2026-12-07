package com.mepekena.mepe_kena.payment;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentFactoryTest {
    private static final BigDecimal TOTAL = new BigDecimal("193.00");

    private final PaymentFactory factory = new PaymentFactory();

    @Test
    void createsBkashPayment() {
        PaymentMethod payment = factory.create(PaymentType.BKASH);
        assertInstanceOf(BkashPayment.class, payment);

        PaymentResult result = payment.pay(TOTAL);
        assertTrue(result.success());
        assertEquals("PAID", result.status());
        assertTrue(result.reference().matches("BK-[0-9]{5}"));
    }

    @Test
    void createsCardPayment() {
        PaymentMethod payment = factory.create(PaymentType.CARD);
        assertInstanceOf(CardPayment.class, payment);

        PaymentResult result = payment.pay(TOTAL);
        assertTrue(result.success());
        assertEquals("PAID", result.status());
        assertTrue(result.reference().matches("CARD-[0-9]{5}"));
    }

    @Test
    void createsPendingCashOnDeliveryPayment() {
        PaymentMethod payment = factory.create(PaymentType.CASH_ON_DELIVERY);
        assertInstanceOf(CashOnDeliveryPayment.class, payment);

        PaymentResult result = payment.pay(TOTAL);
        assertTrue(result.success());
        assertEquals("PENDING", result.status());
        assertEquals("COD", result.reference());
    }
}
