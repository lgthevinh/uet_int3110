package com.example.internship.dto;

import jakarta.validation.Valid;

/// Additional information sent for an application that needs a supplement.
public record SupplementData(String note, @Valid SelfFoundData changes) {
}
