package com.example.internship.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/// One version of the schedule and guidance of a round.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InternshipPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private InternshipRound round;

    private String planCode;
    private String title;

    @Column(columnDefinition = "text")
    private String content;

    private Integer minDurationWeeks;
    private Instant registrationOpenAt;
    private Instant registrationDeadline;
    private Instant supplementDeadline;
    private Instant reportDeadline;
    private Instant gradingDeadline;

    @Column(name = "is_published")
    private boolean published;

    private Instant publishedAt;

    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    @Column(insertable = false, updatable = false)
    private Instant updatedAt;

    public InternshipPlan(InternshipRound round, String planCode) {
        this.round = round;
        this.planCode = planCode;
    }

    public void configure(
        String title,
        String content,
        Integer minDurationWeeks,
        Instant registrationOpenAt,
        Instant registrationDeadline,
        Instant supplementDeadline,
        Instant reportDeadline,
        Instant gradingDeadline
    ) {
        this.title = title;
        this.content = content;
        this.minDurationWeeks = minDurationWeeks;
        this.registrationOpenAt = registrationOpenAt;
        this.registrationDeadline = registrationDeadline;
        this.supplementDeadline = supplementDeadline;
        this.reportDeadline = reportDeadline;
        this.gradingDeadline = gradingDeadline;
    }

    public void publish(Instant at) {
        this.published = true;
        this.publishedAt = at;
    }
}
