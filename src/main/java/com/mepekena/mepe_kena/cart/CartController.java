package com.mepekena.mepe_kena.cart;

import java.math.BigDecimal;

import com.mepekena.mepe_kena.account.SignedInAccount;
import com.mepekena.mepe_kena.cart.CartFacade.CartSnapshot;
import com.mepekena.mepe_kena.demo.ChickenCurry;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cart")
class CartController {
    private final CartFacade cart;

    CartController(CartFacade cart) {
        this.cart = cart;
    }

    @GetMapping
    CartSnapshot get(@AuthenticationPrincipal SignedInAccount account) {
        return cart.get(account.id());
    }

    @PutMapping("/recipe")
    CartSnapshot build(@AuthenticationPrincipal SignedInAccount account, @Valid @RequestBody CartRecipe recipe) {
        return cart.build(account.id(), recipe);
    }

    @PutMapping("/recipes/{slug}")
    CartSnapshot catalog(@AuthenticationPrincipal SignedInAccount account, @PathVariable String slug,
                         @RequestParam @Min(1) @Max(10) int servings) {
        return cart.buildFromCatalog(account.id(), slug, servings);
    }

    @PutMapping("/demo-recipe")
    CartSnapshot buildDemo(@AuthenticationPrincipal SignedInAccount account, @RequestParam @Min(1) @Max(100) int servings) {
        var ingredients = ChickenCurry.INGREDIENTS.stream()
                .map(ingredient -> new CartRecipe.Ingredient(ingredient.name(), BigDecimal.valueOf(ingredient.quantity()),
                        ingredient.unit(), null))
                .toList();
        return cart.build(account.id(), new CartRecipe(ChickenCurry.NAME, ChickenCurry.BASE_SERVINGS, servings, ingredients));
    }

    @PatchMapping("/items/{id}")
    CartSnapshot changeQuantity(@AuthenticationPrincipal SignedInAccount account, @PathVariable long id,
                                @Valid @RequestBody QuantityUpdate update) {
        return cart.changeQuantity(account.id(), id, update.quantity());
    }

    @DeleteMapping("/items/{id}")
    CartSnapshot remove(@AuthenticationPrincipal SignedInAccount account, @PathVariable long id) {
        return cart.remove(account.id(), id);
    }

    @ExceptionHandler(CartFacade.ProductUnavailable.class)
    ProblemDetail unavailable(CartFacade.ProductUnavailable failure) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, failure.getMessage());
    }

    record QuantityUpdate(@NotNull @DecimalMin("0.001") @Digits(integer = 9, fraction = 3) BigDecimal quantity) {
    }
}
