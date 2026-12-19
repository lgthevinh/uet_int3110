package com.example.domain.internship;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDate;

/// Published internship round with its plan, eligible participants, registration window and preference limit.
@Entity
public class InternshipRound {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(length = 2000)
    private String plan;

    private String eligibility;

    @Column(nullable = false)
    private LocalDate registrationStart;

    @Column(nullable = false)
    private LocalDate registrationEnd;

    @Column(nullable = false)
    private int maxPreferences;

    protected InternshipRound() {
    }

    public InternshipRound(String name, String plan, String eligibility,
                           LocalDate registrationStart, LocalDate registrationEnd, int maxPreferences) {
        this.name = name;
        this.plan = plan;
        this.eligibility = eligibility;
        this.registrationStart = registrationStart;
        this.registrationEnd = registrationEnd;
        this.maxPreferences = maxPreferences;
    }

    /// Whether `date` falls inside the registration window, both ends inclusive.
    public boolean isRegistrationOpen(LocalDate date) {
        return !date.isBefore(registrationStart) && !date.isAfter(registrationEnd);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getPlan() {
        return plan;
    }

    public String getEligibility() {
        return eligibility;
    }

    public LocalDate getRegistrationStart() {
        return registrationStart;
    }

    public LocalDate getRegistrationEnd() {
        return registrationEnd;
    }

    public int getMaxPreferences() {
        return maxPreferences;
    }
}
