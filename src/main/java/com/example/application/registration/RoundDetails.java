package com.example.application.registration;

import com.example.domain.internship.InternshipRound;

import java.time.LocalDate;

/// Plan, eligibility, deadline and conditions of a round, as shown to the student.
public record RoundDetails(
        Long id,
        String name,
        String plan,
        String eligibility,
        LocalDate registrationStart,
        LocalDate registrationEnd,
        int maxPreferences,
        boolean registrationOpen) {

    static RoundDetails from(InternshipRound round) {
        return new RoundDetails(round.getId(), round.getName(), round.getPlan(), round.getEligibility(),
                round.getRegistrationStart(), round.getRegistrationEnd(), round.getMaxPreferences(),
                round.isRegistrationOpen(LocalDate.now()));
    }
}
