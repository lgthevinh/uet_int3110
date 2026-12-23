package com.example.internship.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/// Organization and position found by the student.
public record SelfFoundData(
        @NotBlank @Size(max = 200) String orgName,
        @NotBlank @Size(max = 160) String position,
        @NotBlank @Size(max = 300) String address,
        @NotBlank @Size(max = 255) String contact) {
}
