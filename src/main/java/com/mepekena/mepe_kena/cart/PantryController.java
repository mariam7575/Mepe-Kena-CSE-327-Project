package com.mepekena.mepe_kena.cart;

import java.util.List;

import com.mepekena.mepe_kena.account.AccountService;
import com.mepekena.mepe_kena.account.SignedInAccount;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/pantry/items")
class PantryController {
    private final PantryRepository pantry;
    private final AccountService accounts;

    PantryController(PantryRepository pantry, AccountService accounts) {
        this.pantry = pantry;
        this.accounts = accounts;
    }

    @GetMapping
    List<PantryEntry> list(@AuthenticationPrincipal SignedInAccount account) {
        return pantry.findAllByUserIdOrderByIngredient(account.id()).stream().map(PantryEntry::from).toList();
    }

    @PostMapping
    @Transactional
    @ResponseStatus(HttpStatus.CREATED)
    PantryEntry create(@AuthenticationPrincipal SignedInAccount account, @Valid @RequestBody PantryForm form) {
        accounts.lockUser(account.id());
        PantryItem item = new PantryItem(account.id(), form.ingredient());
        if (item.ingredient().length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        if (pantry.existsByUserIdAndIngredient(account.id(), item.ingredient())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        return PantryEntry.from(pantry.save(item));
    }

    @DeleteMapping("/{id}")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal SignedInAccount account, @PathVariable long id) {
        accounts.lockUser(account.id());
        if (pantry.deleteByIdAndUserId(id, account.id()) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    record PantryForm(@NotBlank @Size(max = 100) String ingredient) {
    }

    record PantryEntry(String id, String ingredient) {
        static PantryEntry from(PantryItem item) {
            return new PantryEntry(item.id().toString(), item.ingredient());
        }
    }
}
