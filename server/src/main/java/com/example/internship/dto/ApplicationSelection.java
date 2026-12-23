package com.example.internship.dto;

import com.example.internship.entity.enums.RegistrationMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/// The student's choice: position ids in priority order, or a self-found organization.
public record ApplicationSelection(
        @NotNull Long roundId,
        @NotNull RegistrationMode mode,
        List<@NotNull Long> positionIds,
        @Valid SelfFoundData selfFound,
        String note) {
}
