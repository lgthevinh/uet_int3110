package com.example.internship.dto;

import jakarta.validation.constraints.NotNull;

/// Scope of a capacity limit: one position, or the whole organization in the round when `positionId` is null.
public record QuotaKey(@NotNull Long roundId, @NotNull Long hostOrgId, Long positionId) {
}
