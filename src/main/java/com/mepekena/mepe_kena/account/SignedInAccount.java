package com.mepekena.mepe_kena.account;

import java.util.List;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

public final class SignedInAccount extends User {
    private final long id;
    private final String role;

    SignedInAccount(Account account) {
        super(account.email(), account.passwordHash(),
                List.of(new SimpleGrantedAuthority("ROLE_" + account.role())));
        this.id = account.id();
        this.role = account.role();
    }

    public long id() {
        return id;
    }

    String role() {
        return role;
    }
}
