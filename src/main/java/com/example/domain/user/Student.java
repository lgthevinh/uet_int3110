package com.example.domain.user;

import com.example.domain.internship.InternshipRound;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

/// Profile of a student taking part in internships; linked one-to-one with an account.
@Entity
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false, unique = true)
    private Account account;

    @Column(nullable = false, unique = true, length = 20)
    private String studentCode;

    @Column(nullable = false, length = 120)
    private String fullName;

    @Column(length = 24)
    private String cohort;

    @Column(length = 100)
    private String major;

    @Column(length = 20)
    private String phone;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    protected Student() {
    }

    public Student(Account account, String studentCode, String fullName, String cohort, String major, String phone) {
        this.account = account;
        this.studentCode = studentCode;
        this.fullName = fullName;
        this.cohort = cohort;
        this.major = major;
        this.phone = phone;
    }

    /// Whether the student's cohort is among the cohorts targeted by `round`.
    public boolean isEligibleFor(InternshipRound round) {
        return round.allowsCohort(cohort);
    }

    public Long getId() {
        return id;
    }

    public Account getAccount() {
        return account;
    }

    public String getStudentCode() {
        return studentCode;
    }

    public String getFullName() {
        return fullName;
    }

    public String getCohort() {
        return cohort;
    }

    public String getMajor() {
        return major;
    }

    public String getPhone() {
        return phone;
    }
}
