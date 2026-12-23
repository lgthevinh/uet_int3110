package com.example.internship.entity;

import com.example.internship.entity.enums.RoundStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;

/// Internship round of a course.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InternshipRound {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String roundCode;
    private String roundName;
    private String courseCode;
    private String academicYear;
    private String semester;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer maxPreferences;

    /// Comma-separated cohorts; blank admits every cohort.
    private String targetCohorts;

    private boolean allowSelfFound;
    private boolean resultPublished;

    @Enumerated(EnumType.STRING)
    private RoundStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private InternshipCoordinator createdBy;

    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    @Column(insertable = false, updatable = false)
    private Instant updatedAt;

    public InternshipRound(String roundCode, RoundStatus status, InternshipCoordinator createdBy) {
        this.roundCode = roundCode;
        this.status = status;
        this.createdBy = createdBy;
    }

    public void configure(
        String roundName,
        String courseCode,
        String academicYear,
        String semester,
        LocalDate startDate,
        LocalDate endDate,
        Integer maxPreferences,
        String targetCohorts,
        boolean allowSelfFound
    ) {
        this.roundName = roundName;
        this.courseCode = courseCode;
        this.academicYear = academicYear;
        this.semester = semester;
        this.startDate = startDate;
        this.endDate = endDate;
        this.maxPreferences = maxPreferences;
        this.targetCohorts = targetCohorts;
        this.allowSelfFound = allowSelfFound;
    }

    public boolean isPublished() {
        return status != RoundStatus.DRAFT;
    }

    public boolean isOpen() {
        return isPublished() && status != RoundStatus.CLOSED;
    }

    public boolean allowsCohort(String cohort) {
        return (
            targetCohorts == null ||
            targetCohorts.isBlank() ||
            Arrays.stream(targetCohorts.split(",")).anyMatch(target -> target.strip().equals(cohort))
        );
    }
}
