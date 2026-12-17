package com.mepekena.mepe_kena.store;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/** How many units of a product are in stock. Table: inventory. */
@Entity
@Table(name = "inventory")
public class Inventory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false, unique = true)
    private StoreProduct product;

    /** Packs in stock, or priced portions (e.g. 100 g) for loose items. */
    @Column(name = "stock_units", nullable = false)
    private int stockUnits;

    protected Inventory() {
    }

    public Inventory(StoreProduct product, int stockUnits) {
        this.product = product;
        setStockUnits(stockUnits);
    }

    public boolean hasAtLeast(int units) {
        return stockUnits >= units;
    }

    public void setStockUnits(int stockUnits) {
        if (stockUnits < 0) {
            throw new IllegalArgumentException("Stock cannot be negative");
        }
        this.stockUnits = stockUnits;
    }

    public Long getId() {
        return id;
    }

    public StoreProduct getProduct() {
        return product;
    }

    public int getStockUnits() {
        return stockUnits;
    }
}
