package com.example.domain.internship;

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
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

/// Position offered by a host organization in a round, with an optional capacity.
@Entity
public class InternshipPosition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "round_id", nullable = false)
    private InternshipRound round;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "host_org_id", nullable = false)
    private HostOrganization hostOrganization;

    @Column(nullable = false, unique = true, length = 32)
    private String positionCode;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(length = 100)
    private String domainField;

    @Column(length = 160)
    private String workLocation;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String jobDescription;

    @Column(columnDefinition = "TEXT")
    private String requirements;

    @Column(length = 255)
    private String contactDetail;

    private Integer capacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private PublishStatus publishStatus;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    protected InternshipPosition() {
    }

    public InternshipPosition(InternshipRound round, HostOrganization hostOrganization, String positionCode,
                              String title, String domainField, String workLocation, String jobDescription,
                              String requirements, String contactDetail, Integer capacity) {
        this.round = round;
        this.hostOrganization = hostOrganization;
        this.positionCode = positionCode;
        this.title = title;
        this.domainField = domainField;
        this.workLocation = workLocation;
        this.jobDescription = jobDescription;
        this.requirements = requirements;
        this.contactDetail = contactDetail;
        this.capacity = capacity;
        this.publishStatus = PublishStatus.UNPUBLISHED;
    }

    public void publish() {
        this.publishStatus = PublishStatus.PUBLISHED;
    }

    public boolean isPublished() {
        return publishStatus == PublishStatus.PUBLISHED;
    }

    public Long getId() {
        return id;
    }

    public InternshipRound getRound() {
        return round;
    }

    public HostOrganization getHostOrganization() {
        return hostOrganization;
    }

    public String getPositionCode() {
        return positionCode;
    }

    public String getTitle() {
        return title;
    }

    public String getDomainField() {
        return domainField;
    }

    public String getWorkLocation() {
        return workLocation;
    }

    public String getJobDescription() {
        return jobDescription;
    }

    public String getRequirements() {
        return requirements;
    }

    public String getContactDetail() {
        return contactDetail;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public PublishStatus getPublishStatus() {
        return publishStatus;
    }
}
