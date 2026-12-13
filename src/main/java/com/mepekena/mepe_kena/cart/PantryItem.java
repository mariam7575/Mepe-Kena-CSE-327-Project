package com.mepekena.mepe_kena.cart;

import java.util.Locale;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "pantry_items")
class PantryItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private long userId;

    @Column(nullable = false, length = 100)
    private String ingredient;

    protected PantryItem() {
    }

    PantryItem(long userId, String ingredient) {
        this.userId = userId;
        this.ingredient = normalize(ingredient);
    }

    static String normalize(String ingredient) {
        return ingredient.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    Long id() {
        return id;
    }

    String ingredient() {
        return ingredient;
    }
}
