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

/// Verifies credentials and account status, and produces the authenticated identity.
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
        // Same message for unknown username and wrong password, so the response does not reveal which accounts exist.
        Account account = userDB.findByUsername(credentials.username())
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));
        if (!passwordEncoder.matches(credentials.password(), account.getPasswordHash())) {
            throw new BadCredentialsException("Invalid username or password");
        }
        if (!account.isActive()) {
            throw new DisabledException("Account is " + account.getStatus().name().toLowerCase());
        }

        var principal = new AccountPrincipal(account.getId(), account.getUsername(), account.getRole());
        var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + account.getRole()));
        return UsernamePasswordAuthenticationToken.authenticated(principal, null, authorities);
    }
}
