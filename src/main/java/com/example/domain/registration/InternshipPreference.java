package com.example.domain.registration;

import com.example.domain.internship.InternshipPosition;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

/// One ranked choice of position inside an application; does not reserve quota.
@Entity
public class InternshipPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private InternshipApplication application;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private InternshipPosition position;

    @Column(nullable = false)
    private int priority;

    protected InternshipPreference() {
    }

    InternshipPreference(InternshipApplication application, InternshipPosition position, int priority) {
        this.application = application;
        this.position = position;
        this.priority = priority;
    }

    public InternshipPosition getPosition() {
        return position;
    }

    public int getPriority() {
        return priority;
    }
}
