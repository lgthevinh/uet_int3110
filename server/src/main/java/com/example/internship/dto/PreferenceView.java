package com.example.internship.dto;

import com.example.internship.entity.InternshipPreference;
import com.example.internship.entity.enums.PreferenceStatus;

/// Ranked position of an application.
public record PreferenceView(
    Long preferenceId,
    Long positionId,
    String hostOrgName,
    String title,
    int priorityOrder,
    PreferenceStatus status
) {

    public static PreferenceView from(InternshipPreference preference) {
        return new PreferenceView(
            preference.getId(),
            preference.getPosition().getId(),
            preference.getPosition().getHostOrg().getOrgName(),
            preference.getPosition().getTitle(),
            preference.getPriorityOrder(),
            preference.getStatus()
        );
    }
}
