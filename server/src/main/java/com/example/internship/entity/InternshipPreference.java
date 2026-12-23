package com.example.internship.entity;

import com.example.internship.entity.enums.PreferenceStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/// Ranked choice of a position in an application.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InternshipPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String preferenceCode;

    @ManyToOne(fetch = FetchType.LAZY)
    private InternshipApplication application;

    @ManyToOne(fetch = FetchType.LAZY)
    private InternshipPosition position;

    private int priorityOrder;

    @Enumerated(EnumType.STRING)
    private PreferenceStatus status = PreferenceStatus.PENDING;

    @Column(columnDefinition = "text")
    private String decisionNote;

    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    @Column(insertable = false, updatable = false)
    private Instant updatedAt;

    InternshipPreference(InternshipApplication application, InternshipPosition position, int priorityOrder) {
        this.preferenceCode = application.getApplicationCode() + "-" + priorityOrder;
        this.application = application;
        this.position = position;
        this.priorityOrder = priorityOrder;
    }
}
