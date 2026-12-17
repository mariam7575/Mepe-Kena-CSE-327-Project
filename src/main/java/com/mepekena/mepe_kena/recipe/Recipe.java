package com.mepekena.mepe_kena.recipe;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A recipe. Its quantities are stored for {@code baseServings} people. Table: recipes. */
@Entity
@Table(name = "recipes")
public class Recipe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100, unique = true)
    private String slug;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 50)
    private String cuisine;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(name = "prep_minutes", nullable = false)
    private int prepMinutes;

    @Column(name = "cook_minutes", nullable = false)
    private int cookMinutes;

    @Column(name = "base_servings", nullable = false)
    private int baseServings;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @ElementCollection
    @CollectionTable(name = "recipe_dietary_tags", joinColumns = @JoinColumn(name = "recipe_id"))
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "tag", nullable = false, length = 20)
    private Set<DietaryTag> dietaryTags = EnumSet.noneOf(DietaryTag.class);

    @OneToMany(mappedBy = "recipe", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder")
    private List<RecipeQuantity> quantities = new ArrayList<>();

    @OneToMany(mappedBy = "recipe", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("stepNumber")
    private List<RecipeStep> steps = new ArrayList<>();

    protected Recipe() {
    }

    public Recipe(String slug, String title, String cuisine, String description,
                  int prepMinutes, int cookMinutes, int baseServings) {
        this.slug = slug;
        this.title = title;
        this.cuisine = cuisine;
        this.description = description;
        this.prepMinutes = prepMinutes;
        this.cookMinutes = cookMinutes;
        this.baseServings = baseServings;
    }

    /** Admin edit: changes everything except the slug (the slug is the recipe's address). */
    public void update(String title, String cuisine, String description,
                       int prepMinutes, int cookMinutes, int baseServings) {
        this.title = title;
        this.cuisine = cuisine;
        this.description = description;
        this.prepMinutes = prepMinutes;
        this.cookMinutes = cookMinutes;
        this.baseServings = baseServings;
    }

    public Long getId() {
        return id;
    }

    public String getSlug() {
        return slug;
    }

    public String getTitle() {
        return title;
    }

    public String getCuisine() {
        return cuisine;
    }

    public String getDescription() {
        return description;
    }

    public int getPrepMinutes() {
        return prepMinutes;
    }

    public int getCookMinutes() {
        return cookMinutes;
    }

    public int getTotalMinutes() {
        return prepMinutes + cookMinutes;
    }

    public int getBaseServings() {
        return baseServings;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public Set<DietaryTag> getDietaryTags() {
        return dietaryTags;
    }

    public List<RecipeQuantity> getQuantities() {
        return quantities;
    }

    public List<RecipeStep> getSteps() {
        return steps;
    }
}
