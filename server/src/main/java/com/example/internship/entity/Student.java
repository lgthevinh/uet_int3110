package com.example.internship.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/// Student profile linked to an account.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    private Account account;

    private String studentCode;
    private String fullName;
    private String cohort;
    private String major;
    private String phone;

    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    @Column(insertable = false, updatable = false)
    private Instant updatedAt;

    public Student(Account account, String studentCode, String fullName, String cohort, String major, String phone) {
        this.account = account;
        this.studentCode = studentCode;
        this.fullName = fullName;
        this.cohort = cohort;
        this.major = major;
        this.phone = phone;
    }

    public boolean isOwnedBy(Account other) {
        return account.getId().equals(other.getId());
    }
}
