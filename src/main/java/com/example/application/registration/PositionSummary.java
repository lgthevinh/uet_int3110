package com.example.application.registration;

import com.example.domain.internship.InternshipPosition;

/// A published position with its host organization.
public record PositionSummary(Long id, String hostOrganization, String title, String description, int quota) {

    static PositionSummary from(InternshipPosition position) {
        return new PositionSummary(position.getId(), position.getHostOrganization(), position.getTitle(),
                position.getDescription(), position.getQuota());
    }
}
