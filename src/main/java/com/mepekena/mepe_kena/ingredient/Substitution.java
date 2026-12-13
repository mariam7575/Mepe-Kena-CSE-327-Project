package com.mepekena.mepe_kena.ingredient;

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

/** "If X is unavailable, use Y" (FR8). Table: substitutions. */
@Entity
@Table(name = "substitutions")
public class Substitution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ingredient_id", nullable = false)
    private Ingredient ingredient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "substitute_id", nullable = false)
    private Ingredient substitute;

    /** Amount of substitute per 1 unit of the original, e.g. 0.3 for dried herbs. */
    @Column(nullable = false, precision = 6, scale = 3)
    private BigDecimal ratio;

    @Column(nullable = false, length = 255)
    private String note;

    protected Substitution() {
    }

    public Long getId() {
        return id;
    }

    public Ingredient getIngredient() {
        return ingredient;
    }

    public Ingredient getSubstitute() {
        return substitute;
    }

    public BigDecimal getRatio() {
        return ratio;
    }

    public String getNote() {
        return note;
    }
}
