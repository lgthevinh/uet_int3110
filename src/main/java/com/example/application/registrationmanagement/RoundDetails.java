package com.example.application.registrationmanagement;

import com.example.domain.internship.InternshipPlan;
import com.example.domain.internship.InternshipRound;

import java.time.Instant;

/// Plan, target cohorts, deadline and conditions of a round, as shown to the student.
public record RoundDetails(
        Long roundId,
        String roundName,
        String planContent,
        String targetCohorts,
        Instant registrationOpenAt,
        Instant registrationDeadline,
        Integer maxPreferences,
        boolean allowSelfFound,
        boolean registrationOpen) {

    static RoundDetails from(InternshipRound round, InternshipPlan plan, Instant now) {
        return new RoundDetails(round.getId(), round.getRoundName(), plan.getContent(), round.getTargetCohorts(),
                plan.getRegistrationOpenAt(), plan.getRegistrationDeadline(), round.getMaxPreferences(),
                round.isAllowSelfFound(), plan.isRegistrationOpen(now));
    }
}
