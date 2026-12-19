package com.example.application.authentication;

import jakarta.validation.constraints.NotBlank;

/// Login and password submitted by the user.
public record Credentials(@NotBlank String login, @NotBlank String password) {
}
