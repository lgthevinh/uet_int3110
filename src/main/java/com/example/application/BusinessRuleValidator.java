package com.example.application;

import com.example.domain.internship.InternshipPosition;
import com.example.domain.registration.InternshipApplication;
import com.example.domain.registration.InternshipPreference;
import org.springframework.stereotype.Component;

/// Checks the registration rules of an application: eligibility, registration mode, preference limit
/// and published positions.
@Component
public class BusinessRuleValidator {

    public void validate(InternshipApplication application) {
        var round = application.getRound();
        if (!application.getStudent().isEligibleFor(round)) {
            throw new BusinessRuleException("Your cohort is not eligible for round '" + round.getRoundName() + "'");
        }

        int preferenceCount = application.getPreferences().size();
        if (application.isSelfFound()) {
            if (!round.isAllowSelfFound()) {
                throw new BusinessRuleException("This round does not accept self-found organizations");
            }
            if (preferenceCount > 0) {
                throw new BusinessRuleException("Choose preferences or a self-found organization, not both");
            }
            return;
        }

        if (preferenceCount == 0) {
            throw new BusinessRuleException("At least one preference or a self-found organization is required");
        }
        if (round.getMaxPreferences() != null && preferenceCount > round.getMaxPreferences()) {
            throw new BusinessRuleException("At most " + round.getMaxPreferences() + " preferences are allowed");
        }
        long distinctPositions = application.getPreferences().stream()
                .map(InternshipPreference::getPosition)
                .map(InternshipPosition::getId)
                .distinct()
                .count();
        if (distinctPositions != preferenceCount) {
            throw new BusinessRuleException("A position can be chosen only once");
        }
        for (InternshipPreference preference : application.getPreferences()) {
            if (!preference.getPosition().isPublished()) {
                throw new BusinessRuleException("Position " + preference.getPosition().getId() + " is not published");
            }
        }
    }
}
