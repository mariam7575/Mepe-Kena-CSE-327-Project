package com.mepekena.mepe_kena.payment;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentFactoryTest {
    private static final BigDecimal TOTAL = new BigDecimal("193.00");

    private final PaymentFactoryRegistry factories = new PaymentFactoryRegistry(List.of(
            new BkashPaymentFactory(), new CardPaymentFactory(), new CashOnDeliveryPaymentFactory()));

    @Test
    void createsBkashPayment() {
        PaymentMethod payment = factories.forType(PaymentType.BKASH).createPaymentMethod();
        assertInstanceOf(BkashPayment.class, payment);

        PaymentResult result = payment.pay(TOTAL);
        assertTrue(result.success());
        assertEquals("PAID", result.status());
        assertTrue(result.reference().matches("BK-[0-9]{5}"));
    }

    @Test
    void createsCardPayment() {
        PaymentMethod payment = factories.forType(PaymentType.CARD).createPaymentMethod();
        assertInstanceOf(CardPayment.class, payment);

        PaymentResult result = payment.pay(TOTAL);
        assertTrue(result.success());
        assertEquals("PAID", result.status());
        assertTrue(result.reference().matches("CARD-[0-9]{5}"));
    }

    @Test
    void createsPendingCashOnDeliveryPayment() {
        PaymentMethod payment = factories.forType(PaymentType.CASH_ON_DELIVERY).createPaymentMethod();
        assertInstanceOf(CashOnDeliveryPayment.class, payment);

        PaymentResult result = payment.pay(TOTAL);
        assertTrue(result.success());
        assertEquals("PENDING", result.status());
        assertEquals("COD", result.reference());
    }
}
