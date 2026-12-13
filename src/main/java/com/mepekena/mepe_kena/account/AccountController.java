package com.mepekena.mepe_kena.account;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class AccountController {
    private final AccountService accounts;

    AccountController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/auth/csrf")
    CsrfResponse csrf(CsrfToken token) {
        return new CsrfResponse(token.getHeaderName(), token.getToken());
    }

    @GetMapping("/auth/session")
    SessionResponse session(@AuthenticationPrincipal SignedInAccount account) {
        return sessionResponse(accounts.findAccount(account.id()), account);
    }

    @PatchMapping("/profile")
    SessionResponse updateProfile(@AuthenticationPrincipal SignedInAccount account,
                                  @Valid @RequestBody ProfileRequest request) {
        return sessionResponse(accounts.rename(account.id(), request.displayName()), account);
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    void register(@Valid @RequestBody RegistrationRequest request) {
        accounts.register(request.email(), request.displayName(), request.password());
    }

    private SessionResponse sessionResponse(Account account, SignedInAccount principal) {
        return new SessionResponse(Long.toString(principal.id()), account.email(), account.displayName(), principal.role());
    }

    record ProfileRequest(@NotBlank @Size(max = 100) String displayName) {
    }

    record CsrfResponse(String headerName, String token) {
    }

    record SessionResponse(String id, String email, String displayName, String role) {
    }

    record RegistrationRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 100) String displayName,
            @NotNull @Size(min = 15, max = 72) String password
    ) {
    }
}
