package com.example.application.registrationmanagement;

import com.example.domain.registration.ApplicationAttachment;
import com.example.domain.registration.ApplicationStatus;
import com.example.domain.registration.InternshipApplication;
import com.example.domain.registration.RegistrationMode;

import java.time.Instant;
import java.util.List;

/// An application as returned to the student; `applicationId`, `status` and `submittedAt` are null for a preview.
public record ApplicationResult(
        Long applicationId,
        String applicationCode,
        Long roundId,
        RegistrationMode registrationMode,
        ApplicationStatus status,
        Instant submittedAt,
        List<PreferenceView> preferences,
        String selfFoundOrgName,
        List<String> attachmentNames) {

    static ApplicationResult from(InternshipApplication application) {
        return new ApplicationResult(application.getId(), application.getApplicationCode(),
                application.getRound().getId(), application.getRegistrationMode(), application.getStatus(),
                application.getSubmittedAt(),
                application.getPreferences().stream().map(PreferenceView::from).toList(),
                application.getSelfFoundOrgName(),
                application.getAttachments().stream().map(ApplicationAttachment::getOriginalFilename).toList());
    }
}
