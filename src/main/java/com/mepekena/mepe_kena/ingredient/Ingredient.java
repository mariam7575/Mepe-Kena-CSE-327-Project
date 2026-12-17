package com.mepekena.mepe_kena.ingredient;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A generic cooking ingredient, e.g. "onion" or "turmeric powder". Table: ingredients. */
@Entity
@Table(name = "ingredients")
public class Ingredient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100, unique = true)
    private String name;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private IngredientCategory category;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "purchase_type", nullable = false, length = 20)
    private PurchaseType purchaseType;

    /** Unit the ingredient is sold in: "g" or "ml". */
    @Column(name = "retail_unit", nullable = false, length = 10)
    private String retailUnit;

    /** Weight of one level teaspoon, for converting spoon measures to grams. */
    @Column(name = "grams_per_tsp", precision = 8, scale = 3)
    private BigDecimal gramsPerTsp;

    /** Weight of one piece, clove or leaf. */
    @Column(name = "grams_per_piece", precision = 8, scale = 3)
    private BigDecimal gramsPerPiece;

    @Column(name = "is_common_staple", nullable = false)
    private boolean commonStaple;

    protected Ingredient() {
    }

    public Ingredient(String name, IngredientCategory category, PurchaseType purchaseType, String retailUnit) {
        this.name = name;
        this.category = category;
        this.purchaseType = purchaseType;
        this.retailUnit = retailUnit;
    }

    /** Admin edit: everything except the name, which recipes, products and pantries refer to. */
    public void update(IngredientCategory category, PurchaseType purchaseType, String retailUnit,
                       BigDecimal gramsPerTsp, BigDecimal gramsPerPiece, boolean commonStaple) {
        this.category = category;
        this.purchaseType = purchaseType;
        this.retailUnit = retailUnit;
        this.gramsPerTsp = gramsPerTsp;
        this.gramsPerPiece = gramsPerPiece;
        this.commonStaple = commonStaple;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public IngredientCategory getCategory() {
        return category;
    }

    public PurchaseType getPurchaseType() {
        return purchaseType;
    }

    public String getRetailUnit() {
        return retailUnit;
    }

    public BigDecimal getGramsPerTsp() {
        return gramsPerTsp;
    }

    public BigDecimal getGramsPerPiece() {
        return gramsPerPiece;
    }

    public boolean isCommonStaple() {
        return commonStaple;
    }
}
