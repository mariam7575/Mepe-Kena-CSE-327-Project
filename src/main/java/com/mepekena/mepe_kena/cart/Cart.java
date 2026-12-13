package com.mepekena.mepe_kena.cart;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "carts")
class Cart {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    private long userId;

    @Column(nullable = false, length = 120)
    private String recipeName;

    @Column(nullable = false)
    private int servings;

    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private Set<SavedCartItem> items = new LinkedHashSet<>();

    @ElementCollection
    @CollectionTable(name = "cart_pantry_exclusions", joinColumns = @JoinColumn(name = "cart_id"))
    @Column(name = "ingredient", nullable = false, length = 100)
    private Set<String> pantryExclusions = new LinkedHashSet<>();

    protected Cart() {
    }

    Cart(long userId) {
        this.userId = userId;
    }

    void replace(String recipeName, int servings, List<SavedCartItem> items, Set<String> exclusions) {
        this.recipeName = recipeName;
        this.servings = servings;
        this.items.clear();
        for (SavedCartItem item : items) {
            item.assignTo(this);
            this.items.add(item);
        }
        this.pantryExclusions.clear();
        this.pantryExclusions.addAll(exclusions);
    }

    Optional<SavedCartItem> findItem(long id) {
        return items.stream().filter(item -> item.id() == id).findFirst();
    }

    void remove(SavedCartItem item) {
        items.remove(item);
    }

    Long id() {
        return id;
    }

    String recipeName() {
        return recipeName;
    }

    int servings() {
        return servings;
    }

    Set<SavedCartItem> items() {
        return items;
    }

    Set<String> pantryExclusions() {
        return pantryExclusions;
    }
}
