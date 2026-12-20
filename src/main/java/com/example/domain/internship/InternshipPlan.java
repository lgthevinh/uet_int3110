package com.example.domain.internship;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

/// Plan of a round: guidance content and the registration, supplement, report and grading deadlines.
@Entity
public class InternshipPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "round_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private InternshipRound round;

    @Column(nullable = false, unique = true, length = 32)
    private String planCode;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    private Integer minDurationWeeks;

    @Column(nullable = false)
    private Instant registrationOpenAt;

    @Column(nullable = false)
    private Instant registrationDeadline;

    private Instant supplementDeadline;

    @Column(nullable = false)
    private Instant reportDeadline;

    @Column(nullable = false)
    private Instant gradingDeadline;

    @Column(name = "is_published", nullable = false)
    private boolean published;

    private Instant publishedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    protected InternshipPlan() {
    }

    public InternshipPlan(InternshipRound round, String planCode, String title, String content, Integer minDurationWeeks,
                          Instant registrationOpenAt, Instant registrationDeadline, Instant supplementDeadline,
                          Instant reportDeadline, Instant gradingDeadline) {
        this.round = round;
        this.planCode = planCode;
        this.title = title;
        this.content = content;
        this.minDurationWeeks = minDurationWeeks;
        this.registrationOpenAt = registrationOpenAt;
        this.registrationDeadline = registrationDeadline;
        this.supplementDeadline = supplementDeadline;
        this.reportDeadline = reportDeadline;
        this.gradingDeadline = gradingDeadline;
    }

    /// Whether `at` falls inside the registration window, both ends inclusive.
    public boolean isRegistrationOpen(Instant at) {
        return !at.isBefore(registrationOpenAt) && !at.isAfter(registrationDeadline);
    }

    public void publish(Instant at) {
        this.published = true;
        this.publishedAt = at;
    }

    public Long getId() {
        return id;
    }

    public InternshipRound getRound() {
        return round;
    }

    public String getPlanCode() {
        return planCode;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public Integer getMinDurationWeeks() {
        return minDurationWeeks;
    }

    public Instant getRegistrationOpenAt() {
        return registrationOpenAt;
    }

    public Instant getRegistrationDeadline() {
        return registrationDeadline;
    }

    public Instant getSupplementDeadline() {
        return supplementDeadline;
    }

    public Instant getReportDeadline() {
        return reportDeadline;
    }

    public Instant getGradingDeadline() {
        return gradingDeadline;
    }

    public boolean isPublished() {
        return published;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }
}
