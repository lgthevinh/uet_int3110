package com.example.internship.controller.authentication;

import com.example.internship.dto.AccountPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/// REST endpoint of the current session; login and logout are handled by `SecurityGateway`.
@RestController
@RequestMapping("/api/auth")
class LoginEndpoint {

    @GetMapping("/me")
    AccountPrincipal currentAccount(@AuthenticationPrincipal AccountPrincipal principal) {
        return principal;
    }
}
