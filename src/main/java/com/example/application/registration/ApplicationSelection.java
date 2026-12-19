package com.example.application.registration;

import jakarta.validation.constraints.Size;

import java.util.List;

/// The student's choice: position ids ranked by priority, or a self-contacted organization.
public record ApplicationSelection(
        List<Long> positionIds,
        @Size(max = 255) String selfContactOrganization,
        @Size(max = 2000) String selfContactDescription) {

    public List<Long> positionIdsOrEmpty() {
        return positionIds == null ? List.of() : positionIds;
    }
}
