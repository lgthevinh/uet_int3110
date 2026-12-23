package com.example.internship.dto;

import jakarta.validation.constraints.NotBlank;

/// Username and password submitted by the user.
public record Credentials(@NotBlank String username, @NotBlank String password) {
}
