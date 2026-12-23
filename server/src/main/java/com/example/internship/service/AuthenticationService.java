package com.example.internship.service;

import com.example.internship.dto.AccountPrincipal;
import com.example.internship.dto.Credentials;
import com.example.internship.entity.Account;
import com.example.internship.repository.UserDB;
import lombok.RequiredArgsConstructor;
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
@RequiredArgsConstructor
public class AuthenticationService {

    private final UserDB userDB;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public Authentication authenticate(Credentials credentials) {
        // Same message for unknown username and wrong password, so the response does not reveal which accounts exist.
        Account account = userDB
            .findByLogin(credentials.username())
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
