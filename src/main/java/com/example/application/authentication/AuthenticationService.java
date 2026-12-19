package com.example.application.authentication;

import com.example.domain.user.Account;
import com.example.persistence.UserDB;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/// Verifies credentials, account status and role, and produces the authenticated identity.
@Service
public class AuthenticationService {

    private final UserDB userDB;
    private final PasswordEncoder passwordEncoder;

    public AuthenticationService(UserDB userDB, PasswordEncoder passwordEncoder) {
        this.userDB = userDB;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public Authentication authenticate(Credentials credentials) {
        // Same message for unknown login and wrong password, so the response does not reveal which accounts exist.
        Account account = userDB.findByLogin(credentials.login())
                .orElseThrow(() -> new BadCredentialsException("Invalid login or password"));
        if (!passwordEncoder.matches(credentials.password(), account.getPasswordHash())) {
            throw new BadCredentialsException("Invalid login or password");
        }
        if (account.getStatus() != Account.Status.ACTIVE) {
            throw new DisabledException("Account is restricted");
        }

        var principal = new AccountPrincipal(account.getId(), account.getLogin(), account.getFullName(), account.getRole());
        var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + account.getRole()));
        return UsernamePasswordAuthenticationToken.authenticated(principal, null, authorities);
    }
}
