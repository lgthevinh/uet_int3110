package com.example.application.authentication;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/// Coordinates the login use case.
@Service
public class LoginController {

    private final AuthenticationService authenticationService;

    public LoginController(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    public Authentication login(Credentials credentials) {
        return authenticationService.authenticate(credentials);
    }
}
