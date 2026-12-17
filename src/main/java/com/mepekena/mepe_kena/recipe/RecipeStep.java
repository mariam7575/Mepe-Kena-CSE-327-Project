package com.mepekena.mepe_kena.recipe;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** One numbered cooking instruction. Table: recipe_steps. */
@Entity
@Table(name = "recipe_steps")
public class RecipeStep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipe_id", nullable = false)
    private Recipe recipe;

    @Column(name = "step_number", nullable = false)
    private int stepNumber;

    @Column(nullable = false, length = 1000)
    private String instruction;

    protected RecipeStep() {
    }

    public RecipeStep(Recipe recipe, int stepNumber, String instruction) {
        this.recipe = recipe;
        this.stepNumber = stepNumber;
        this.instruction = instruction;
    }

    public Long getId() {
        return id;
    }

    public Recipe getRecipe() {
        return recipe;
    }

    public int getStepNumber() {
        return stepNumber;
    }

    public String getInstruction() {
        return instruction;
    }
}
