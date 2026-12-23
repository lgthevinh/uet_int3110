package com.example.internship.dto;

import com.example.internship.entity.InternshipApplication;
import com.example.internship.entity.enums.ApplicationStatus;

import java.time.Instant;

/// Saved application together with its internship record.
public record ApplicationResult(
    Long applicationId,
    String applicationCode,
    Long recordId,
    ApplicationStatus status,
    Instant submittedAt
) {

    public static ApplicationResult from(InternshipApplication application, Long recordId) {
        return new ApplicationResult(
            application.getId(),
            application.getApplicationCode(),
            recordId,
            application.getStatus(),
            application.getSubmittedAt()
        );
    }
}
