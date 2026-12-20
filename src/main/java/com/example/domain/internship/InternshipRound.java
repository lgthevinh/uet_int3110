package com.example.domain.internship;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;

/// Internship round of a course with its own configuration: target cohorts, preference limit and self-found option.
@Entity
public class InternshipRound {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String roundCode;

    @Column(nullable = false, length = 160)
    private String roundName;

    @Column(nullable = false, length = 20)
    private String courseCode;

    @Column(nullable = false, length = 20)
    private String academicYear;

    @Column(nullable = false, length = 32)
    private String semester;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    private Integer maxPreferences;

    @Column(length = 200)
    private String targetCohorts;

    @Column(nullable = false)
    private boolean allowSelfFound;

    @Column(nullable = false)
    private boolean resultPublished;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private RoundStatus status;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    protected InternshipRound() {
    }

    public InternshipRound(String roundCode, String roundName, String courseCode, String academicYear, String semester,
                           LocalDate startDate, LocalDate endDate, Integer maxPreferences, String targetCohorts,
                           boolean allowSelfFound, RoundStatus status) {
        this.roundCode = roundCode;
        this.roundName = roundName;
        this.courseCode = courseCode;
        this.academicYear = academicYear;
        this.semester = semester;
        this.startDate = startDate;
        this.endDate = endDate;
        this.maxPreferences = maxPreferences;
        this.targetCohorts = targetCohorts;
        this.allowSelfFound = allowSelfFound;
        this.status = status;
    }

    /// Whether the round has been made visible to students.
    public boolean isPublished() {
        return status != RoundStatus.DRAFT;
    }

    /// Whether `cohort` is listed in the comma-separated target cohorts; a round without targets admits every cohort.
    public boolean allowsCohort(String cohort) {
        if (targetCohorts == null || targetCohorts.isBlank()) {
            return true;
        }
        return cohort != null && Arrays.stream(targetCohorts.split(",")).map(String::strip).anyMatch(cohort::equals);
    }

    public Long getId() {
        return id;
    }

    public String getRoundCode() {
        return roundCode;
    }

    public String getRoundName() {
        return roundName;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public String getSemester() {
        return semester;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public Integer getMaxPreferences() {
        return maxPreferences;
    }

    public String getTargetCohorts() {
        return targetCohorts;
    }

    public boolean isAllowSelfFound() {
        return allowSelfFound;
    }

    public boolean isResultPublished() {
        return resultPublished;
    }

    public RoundStatus getStatus() {
        return status;
    }
}
