package com.example.application.registrationmanagement;

import com.example.domain.internship.InternshipPosition;

/// A published position with its host organization.
public record PositionSummary(Long positionId, String hostOrgName, String title, String jobDescription,
                              Integer capacity) {

    static PositionSummary from(InternshipPosition position) {
        return new PositionSummary(position.getId(), position.getHostOrganization().getOrgName(), position.getTitle(),
                position.getJobDescription(), position.getCapacity());
    }
}
