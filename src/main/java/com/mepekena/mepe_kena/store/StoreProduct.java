package com.mepekena.mepe_kena.store;

import java.math.BigDecimal;

import com.mepekena.mepe_kena.ingredient.Ingredient;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * One item a store sells. Table: products.
 * For loose items, packSize is the priced portion (e.g. 100 g) and price is the price of that portion.
 */
@Entity
@Table(name = "products")
public class StoreProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ingredient_id", nullable = false)
    private Ingredient ingredient;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "pack_size", nullable = false, precision = 10, scale = 3)
    private BigDecimal packSize;

    @Column(name = "pack_unit", nullable = false, length = 10)
    private String packUnit;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "sold_loose", nullable = false)
    private boolean soldLoose;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    protected StoreProduct() {
    }

    public StoreProduct(Store store, Ingredient ingredient) {
        this.store = store;
        this.ingredient = ingredient;
    }

    /** Admin edit of what is sold and for how much. */
    public void update(String name, BigDecimal packSize, String packUnit, BigDecimal price,
                       boolean soldLoose, boolean active) {
        this.name = name;
        this.packSize = packSize;
        this.packUnit = packUnit;
        this.price = price;
        this.soldLoose = soldLoose;
        this.active = active;
    }

    /** Converts to the standard Product used by the purchase strategies. */
    public Product toProduct() {
        return new Product(store.getName(), name, ingredient.getName(),
                packSize.doubleValue(), packUnit, price, soldLoose);
    }

    public Long getId() {
        return id;
    }

    public Store getStore() {
        return store;
    }

    public Ingredient getIngredient() {
        return ingredient;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getPackSize() {
        return packSize;
    }

    public String getPackUnit() {
        return packUnit;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public boolean isSoldLoose() {
        return soldLoose;
    }

    public boolean isActive() {
        return active;
    }
}
