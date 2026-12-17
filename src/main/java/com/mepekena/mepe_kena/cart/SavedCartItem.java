package com.mepekena.mepe_kena.cart;

import java.math.BigDecimal;

import com.mepekena.mepe_kena.store.Product;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "cart_items")
class SavedCartItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cart_id", nullable = false)
    private Cart cart;

    @Column(nullable = false, length = 100)
    private String ingredient;

    @Column(nullable = false, length = 100)
    private String storeName;

    @Column(nullable = false, length = 200)
    private String productName;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal packSize;

    @Column(nullable = false, length = 20)
    private String productUnit;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private boolean soldLoose;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal lineTotal;

    protected SavedCartItem() {
    }

    SavedCartItem(String ingredient, Product product, CartItem purchase) {
        this.ingredient = ingredient;
        this.storeName = product.store();
        this.productName = product.name();
        this.packSize = BigDecimal.valueOf(product.packSize());
        this.productUnit = product.unit();
        this.unitPrice = product.price();
        this.soldLoose = product.soldLoose();
        changeQuantity(BigDecimal.valueOf(purchase.quantity()), purchase.price());
    }

    void assignTo(Cart cart) {
        this.cart = cart;
    }

    /** Checkout found a new price for the same product: keep the amount, update the money. */
    void reprice(BigDecimal unitPrice, BigDecimal lineTotal) {
        this.unitPrice = unitPrice;
        this.lineTotal = lineTotal;
    }

    void changeQuantity(BigDecimal quantity, BigDecimal lineTotal) {
        this.quantity = quantity;
        this.lineTotal = lineTotal;
    }

    Product product() {
        return new Product(storeName, productName, ingredient, packSize.doubleValue(), productUnit, unitPrice, soldLoose);
    }

    Long id() {
        return id;
    }

    BigDecimal quantity() {
        return quantity;
    }

    BigDecimal lineTotal() {
        return lineTotal;
    }
}
