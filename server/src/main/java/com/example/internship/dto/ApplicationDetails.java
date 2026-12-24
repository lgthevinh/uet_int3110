package com.example.internship.dto;

import com.example.internship.entity.InternshipApplication;
import com.example.internship.entity.enums.ApplicationStatus;
import com.example.internship.entity.enums.RegistrationMode;

import java.time.Instant;
import java.util.List;

/// Submitted application with its contents; `selfFound` is null for ranked preferences.
public record ApplicationDetails(
    Long applicationId,
    String applicationCode,
    ApplicationStatus status,
    Instant submittedAt,
    RegistrationMode registrationMode,
    SelfFoundData selfFound,
    String note,
    List<PreferenceView> preferences,
    List<AttachmentView> attachments
) {

    public static ApplicationDetails from(InternshipApplication application) {
        SelfFoundData selfFound = application.isSelfFound()
            ? new SelfFoundData(
                application.getSelfFoundOrgName(),
                application.getSelfFoundPosition(),
                application.getSelfFoundAddress(),
                application.getSelfFoundContact()
            )
            : null;
        return new ApplicationDetails(
            application.getId(),
            application.getApplicationCode(),
            application.getStatus(),
            application.getSubmittedAt(),
            application.getRegistrationMode(),
            selfFound,
            application.getNote(),
            application.getPreferences().stream().map(PreferenceView::from).toList(),
            application.getAttachments().stream().map(AttachmentView::from).toList()
        );
    }
}
