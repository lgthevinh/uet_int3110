package com.example.internship.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/// Coordinator profile linked to an account.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InternshipCoordinator {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    private Account account;

    private String coordinatorCode;
    private String fullName;
    private String officeUnit;
    private String phone;

    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    @Column(insertable = false, updatable = false)
    private Instant updatedAt;

    public InternshipCoordinator(
        Account account,
        String coordinatorCode,
        String fullName,
        String officeUnit,
        String phone
    ) {
        this.account = account;
        this.coordinatorCode = coordinatorCode;
        this.fullName = fullName;
        this.officeUnit = officeUnit;
        this.phone = phone;
    }
}
