package com.example.domain.registration;

import com.example.domain.internship.InternshipPosition;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

/// One ranked choice of position inside an application; does not reserve capacity.
@Entity
@Table(uniqueConstraints = {
        @UniqueConstraint(columnNames = {"application_id", "position_id"}),
        @UniqueConstraint(columnNames = {"application_id", "priority_order"})})
public class InternshipPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String preferenceCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private InternshipApplication application;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "position_id", nullable = false)
    private InternshipPosition position;

    @Column(nullable = false)
    private int priorityOrder;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private PreferenceStatus status;

    @Column(columnDefinition = "TEXT")
    private String decisionNote;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    protected InternshipPreference() {
    }

    InternshipPreference(InternshipApplication application, InternshipPosition position, String preferenceCode,
                         int priorityOrder) {
        this.application = application;
        this.position = position;
        this.preferenceCode = preferenceCode;
        this.priorityOrder = priorityOrder;
        this.status = PreferenceStatus.PENDING;
    }

    public Long getId() {
        return id;
    }

    public String getPreferenceCode() {
        return preferenceCode;
    }

    public InternshipPosition getPosition() {
        return position;
    }

    public int getPriorityOrder() {
        return priorityOrder;
    }

    public PreferenceStatus getStatus() {
        return status;
    }

    public String getDecisionNote() {
        return decisionNote;
    }
}
