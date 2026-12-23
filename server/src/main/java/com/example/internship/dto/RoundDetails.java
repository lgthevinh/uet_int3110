package com.example.internship.dto;

import com.example.internship.entity.InternshipPlan;
import com.example.internship.entity.InternshipRound;

import java.time.Instant;

/// Round information shown to a student; the deadline includes the student's extension.
public record RoundDetails(
    Long roundId,
    String roundName,
    String planContent,
    Instant registrationDeadline,
    Integer maxPreferences,
    boolean allowSelfFound
) {

    public static RoundDetails from(InternshipRound round, InternshipPlan plan, Instant deadline) {
        return new RoundDetails(
            round.getId(),
            round.getRoundName(),
            plan.getContent(),
            deadline,
            round.getMaxPreferences(),
            round.isAllowSelfFound()
        );
    }
}
