package com.example.application;

import com.example.domain.internship.InternshipPosition;
import com.example.domain.registration.InternshipApplication;
import com.example.domain.registration.InternshipPreference;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/// Checks the registration rules of an application: deadline, preference limit and required data.
@Component
public class BusinessRuleValidator {

    public void validate(InternshipApplication application) {
        var round = application.getRound();
        if (!round.isRegistrationOpen(LocalDate.now())) {
            throw new BusinessRuleException("Registration for round '" + round.getName() + "' is closed");
        }

        int preferenceCount = application.getPreferences().size();
        if (application.isSelfContact() && preferenceCount > 0) {
            throw new BusinessRuleException("Choose preferences or a self-contacted organization, not both");
        }
        if (!application.isSelfContact() && preferenceCount == 0) {
            throw new BusinessRuleException("At least one preference or a self-contacted organization is required");
        }
        if (preferenceCount > round.getMaxPreferences()) {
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
    }
}
