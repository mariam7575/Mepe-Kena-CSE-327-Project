package com.mepekena.mepe_kena.cart;

import java.util.Collection;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lets other parts of the app put ingredients into a customer's pantry.
 * Anything in the pantry is left out the next time a recipe is added to the cart.
 */
@Service
public class PantryShelf {

    private final PantryRepository pantry;

    PantryShelf(PantryRepository pantry) {
        this.pantry = pantry;
    }

    /** Adds each ingredient the customer doesn't already have. Returns the ones that were new. */
    @Transactional
    public List<String> stockUp(long userId, Collection<String> ingredients) {
        return ingredients.stream()
                .map(PantryItem::normalize)
                .filter(name -> !name.isEmpty() && name.length() <= 100)
                .distinct()
                .filter(name -> !pantry.existsByUserIdAndIngredient(userId, name))
                .peek(name -> pantry.save(new PantryItem(userId, name)))
                .toList();
    }
}
