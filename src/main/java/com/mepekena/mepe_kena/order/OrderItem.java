package com.mepekena.mepe_kena.order;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** One bought product on an order, copied from the cart at checkout. Table: order_items. */
@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    /** Our products-table row, when the item came from it. Null for partner-store items. */
    @Column(name = "product_id")
    private Long productId;

    /** The recipe ingredient this line was bought for, e.g. "turmeric powder". */
    @Column(length = 100)
    private String ingredient;

    @Column(name = "product_name", nullable = false, length = 150)
    private String productName;

    @Column(name = "store_name", nullable = false, length = 100)
    private String storeName;

    @Column(nullable = false, precision = 10, scale = 3)
    private BigDecimal quantity;

    @Column(nullable = false, length = 10)
    private String unit;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "line_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal lineTotal;

    @Column(name = "is_substitute", nullable = false)
    private boolean substitute;

    protected OrderItem() {
    }

    OrderItem(String ingredient, String productName, String storeName, BigDecimal quantity, String unit,
              BigDecimal unitPrice, BigDecimal lineTotal) {
        this.ingredient = ingredient;
        this.productName = productName;
        this.storeName = storeName;
        this.quantity = quantity;
        this.unit = unit;
        this.unitPrice = unitPrice;
        this.lineTotal = lineTotal;
    }

    void assignTo(CustomerOrder order) {
        this.order = order;
    }

    public Long getId() {
        return id;
    }

    public String getIngredient() {
        return ingredient;
    }

    public String getProductName() {
        return productName;
    }

    public String getStoreName() {
        return storeName;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public String getUnit() {
        return unit;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal getLineTotal() {
        return lineTotal;
    }
}
