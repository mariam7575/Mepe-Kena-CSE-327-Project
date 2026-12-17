package com.mepekena.mepe_kena.order;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.mepekena.mepe_kena.payment.PaymentType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * The payment record for an order. Table: payments.
 * Only the method, status and a demo reference are stored: never card or bKash numbers.
 */
@Entity
@Table(name = "payments")
public class OrderPayment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private CustomerOrder order;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private PaymentType method;

    /** PENDING, PAID, FAILED or REFUNDED. */
    @Column(nullable = false, length = 20)
    private String status;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(length = 64)
    private String reference;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    protected OrderPayment() {
    }

    OrderPayment(PaymentType method, String status, BigDecimal amount, String reference) {
        this.method = method;
        this.status = status;
        this.amount = amount;
        this.reference = reference;
    }

    void assignTo(CustomerOrder order) {
        this.order = order;
    }

    public PaymentType getMethod() {
        return method;
    }

    public String getStatus() {
        return status;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getReference() {
        return reference;
    }
}
