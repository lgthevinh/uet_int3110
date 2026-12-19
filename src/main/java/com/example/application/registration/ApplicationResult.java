package com.example.application.registration;

import com.example.domain.registration.ApplicationDocument;
import com.example.domain.registration.InternshipApplication;

import java.time.Instant;
import java.util.List;

/// An application as returned to the student; `id`, `status` and `submittedAt` are null for a preview.
public record ApplicationResult(
        Long id,
        Long roundId,
        InternshipApplication.Status status,
        Instant submittedAt,
        List<Preference> preferences,
        String selfContactOrganization,
        String selfContactDescription,
        List<String> documents) {

    /// One ranked preference of the application.
    public record Preference(int priority, Long positionId, String hostOrganization, String title) {
    }

    static ApplicationResult from(InternshipApplication application) {
        var preferences = application.getPreferences().stream()
                .map(p -> new Preference(p.getPriority(), p.getPosition().getId(),
                        p.getPosition().getHostOrganization(), p.getPosition().getTitle()))
                .toList();
        var documents = application.getDocuments().stream().map(ApplicationDocument::originalName).toList();
        return new ApplicationResult(application.getId(), application.getRound().getId(), application.getStatus(),
                application.getSubmittedAt(), preferences, application.getSelfContactOrganization(),
                application.getSelfContactDescription(), documents);
    }
}
