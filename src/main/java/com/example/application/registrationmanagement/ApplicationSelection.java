package com.example.application.registrationmanagement;

import jakarta.validation.constraints.Size;

import java.util.List;

/// The student's choice: position ids ranked by priority, or a self-found organization.
public record ApplicationSelection(
        List<Long> positionIds,
        @Size(max = 200) String selfFoundOrgName,
        @Size(max = 160) String selfFoundPosition,
        @Size(max = 300) String selfFoundAddress,
        @Size(max = 255) String selfFoundContact) {

    public List<Long> positionIdsOrEmpty() {
        return positionIds == null ? List.of() : positionIds;
    }
}
