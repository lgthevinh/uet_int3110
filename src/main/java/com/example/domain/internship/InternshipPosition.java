package com.example.domain.internship;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

/// Internship position published by a host organization for a round.
@Entity
public class InternshipPosition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private InternshipRound round;

    @Column(nullable = false)
    private String hostOrganization;

    @Column(nullable = false)
    private String title;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private int quota;

    protected InternshipPosition() {
    }

    public InternshipPosition(InternshipRound round, String hostOrganization, String title,
                              String description, int quota) {
        this.round = round;
        this.hostOrganization = hostOrganization;
        this.title = title;
        this.description = description;
        this.quota = quota;
    }

    public Long getId() {
        return id;
    }

    public InternshipRound getRound() {
        return round;
    }

    public String getHostOrganization() {
        return hostOrganization;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public int getQuota() {
        return quota;
    }
}
