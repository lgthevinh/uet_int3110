package com.example.application.authentication;

import jakarta.validation.constraints.NotBlank;

/// Username and password submitted by the user.
public record Credentials(@NotBlank String username, @NotBlank String password) {
}
