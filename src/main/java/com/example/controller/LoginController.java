package com.example.controller;

import com.example.application.authentication.AccountPrincipal;
import com.example.application.authentication.AuthenticationService;
import com.example.application.authentication.Credentials;
import com.example.security.SessionSecurityContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/// REST endpoints for login and the current account; logout is handled by the security filter chain.
@RestController
@RequestMapping("/api/auth")
public class LoginController {

    private final AuthenticationService authenticationService;
    private final SessionSecurityContext sessionSecurityContext;

    public LoginController(AuthenticationService authenticationService, SessionSecurityContext sessionSecurityContext) {
        this.authenticationService = authenticationService;
        this.sessionSecurityContext = sessionSecurityContext;
    }

    @PostMapping("/login")
    public AccountPrincipal login(@Valid @RequestBody Credentials credentials,
                                  HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = authenticationService.authenticate(credentials);
        sessionSecurityContext.establish(request, response, authentication);
        return (AccountPrincipal) authentication.getPrincipal();
    }

    @GetMapping("/me")
    public AccountPrincipal currentAccount(@AuthenticationPrincipal AccountPrincipal principal) {
        return principal;
    }
}
