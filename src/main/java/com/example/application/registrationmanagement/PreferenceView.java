package com.example.application.registrationmanagement;

import com.example.domain.registration.InternshipPreference;
import com.example.domain.registration.PreferenceStatus;

/// One ranked preference of an application.
public record PreferenceView(int priorityOrder, Long positionId, String hostOrgName, String title,
                             PreferenceStatus status) {

    static PreferenceView from(InternshipPreference preference) {
        var position = preference.getPosition();
        return new PreferenceView(preference.getPriorityOrder(), position.getId(),
                position.getHostOrganization().getOrgName(), position.getTitle(), preference.getStatus());
    }
}
