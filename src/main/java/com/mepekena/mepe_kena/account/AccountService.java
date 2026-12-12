package com.mepekena.mepe_kena.account;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
class AccountService implements UserDetailsService {
    private final AccountRepository accounts;
    private final PasswordEncoder passwords;

    AccountService(AccountRepository accounts, PasswordEncoder passwords) {
        this.accounts = accounts;
        this.passwords = passwords;
    }

    @Override
    public SignedInAccount loadUserByUsername(String email) {
        return accounts.findByEmail(normalizeEmail(email))
                .map(SignedInAccount::new)
                .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
    }

    void register(String email, String displayName, String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password exceeds BCrypt's 72-byte limit");
        }

        String normalizedEmail = normalizeEmail(email);
        Account account = new Account(normalizedEmail, displayName.strip(), passwords.encode(password));
        try {
            accounts.saveAndFlush(account);
        } catch (DataIntegrityViolationException exception) {
            if (accounts.existsByEmail(normalizedEmail)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
            }
            throw exception;
        }
    }

    private static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    static final class SignedInAccount extends User {
        private final Long id;
        private final String displayName;
        private final String role;

        SignedInAccount(Account account) {
            super(account.email(), account.passwordHash(),
                    List.of(new SimpleGrantedAuthority("ROLE_" + account.role())));
            this.id = account.id();
            this.displayName = account.displayName();
            this.role = account.role();
        }

        Long id() {
            return id;
        }

        String displayName() {
            return displayName;
        }

        String role() {
            return role;
        }
    }
}
