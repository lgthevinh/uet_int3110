package com.example.internship.validation;

import com.example.internship.dto.FileData;
import com.example.internship.entity.InternshipApplication;
import com.example.internship.entity.InternshipPosition;
import com.example.internship.entity.InternshipPreference;
import com.example.internship.entity.InternshipRound;
import com.example.internship.exception.BusinessRuleException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

/// Checks the business rules of registration.
@Component
public class BusinessRuleValidator {

    private static final Set<String> ATTACHMENT_TYPES = Set.of(
        "application/pdf",
        "image/png",
        "image/jpeg",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );

    /// Registration rules: open round, target cohort, registration mode and preferences.
    public void validate(InternshipApplication application) {
        InternshipRound round = application.getRound();
        check(round.isOpen(), "The round is not open");
        check(round.allowsCohort(application.getStudent().getCohort()), "Your cohort is not eligible for this round");

        var preferences = application.getPreferences();
        if (application.isSelfFound()) {
            check(round.isAllowSelfFound(), "This round does not accept self-found organizations");
            check(preferences.isEmpty(), "Choose preferences or a self-found organization, not both");
            return;
        }
        check(!preferences.isEmpty(), "At least one preference is required");
        check(
            round.getMaxPreferences() == null || preferences.size() <= round.getMaxPreferences(),
            "At most " + round.getMaxPreferences() + " preferences are allowed"
        );
        check(
            preferences.stream().map(InternshipPreference::getPosition).distinct().count() == preferences.size(),
            "A position can be chosen only once"
        );
        for (InternshipPreference preference : preferences) {
            InternshipPosition position = preference.getPosition();
            check(
                position.isPublished() && position.getRound().getId().equals(round.getId()),
                "Position " + position.getId() + " is not available in this round"
            );
        }
    }

    public void validateAttachment(FileData file) {
        check(file.content().length > 0, "File '" + file.originalName() + "' is empty");
        check(ATTACHMENT_TYPES.contains(file.contentType()), "Attachments must be PDF, DOCX, PNG or JPEG files");
    }

    /// Rejects an operation without a deadline or after it.
    public void checkDeadline(Optional<Instant> deadline, Instant now) {
        check(deadline.isPresent(), "This operation is not open to you");
        check(!now.isAfter(deadline.get()), "The deadline has passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new BusinessRuleException(message);
        }
    }
}
