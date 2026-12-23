package com.example.internship.controller.authentication;

import com.example.internship.dto.Credentials;
import com.example.internship.service.AuthenticationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/// Coordinates the login use case.
@Service
@RequiredArgsConstructor
public class LoginController {

    private final AuthenticationService authenticationService;

    public Authentication login(Credentials credentials) {
        return authenticationService.authenticate(credentials);
    }
}
