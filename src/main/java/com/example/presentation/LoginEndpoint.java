package com.example.presentation;

import com.example.application.authentication.AccountPrincipal;
import com.example.application.authentication.Credentials;
import com.example.application.authentication.LoginController;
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
public class LoginEndpoint {

    private final LoginController loginController;
    private final SessionSecurityContext sessionSecurityContext;

    public LoginEndpoint(LoginController loginController, SessionSecurityContext sessionSecurityContext) {
        this.loginController = loginController;
        this.sessionSecurityContext = sessionSecurityContext;
    }

    @PostMapping("/login")
    public AccountPrincipal login(@Valid @RequestBody Credentials credentials,
                                  HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = loginController.login(credentials);
        sessionSecurityContext.establish(request, response, authentication);
        return (AccountPrincipal) authentication.getPrincipal();
    }

    @GetMapping("/me")
    public AccountPrincipal currentAccount(@AuthenticationPrincipal AccountPrincipal principal) {
        return principal;
    }
}
