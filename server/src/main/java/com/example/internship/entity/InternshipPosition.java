package com.example.internship.entity;

import com.example.internship.entity.enums.PublishStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/// Position offered by a host organization in one round.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InternshipPosition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private InternshipRound round;

    @ManyToOne(fetch = FetchType.LAZY)
    private HostOrganization hostOrg;

    private String positionCode;
    private String title;
    private String domainField;
    private String workLocation;

    @Column(columnDefinition = "text")
    private String jobDescription;

    @Column(columnDefinition = "text")
    private String requirements;

    private String contactDetail;

    /// Null means no limit of its own.
    private Integer capacity;

    @Enumerated(EnumType.STRING)
    private PublishStatus publishStatus = PublishStatus.UNPUBLISHED;

    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    @Column(insertable = false, updatable = false)
    private Instant updatedAt;

    public InternshipPosition(InternshipRound round, HostOrganization hostOrg, String positionCode, Integer capacity) {
        this.round = round;
        this.hostOrg = hostOrg;
        this.positionCode = positionCode;
        this.capacity = capacity;
    }

    public void describe(
        String title,
        String domainField,
        String workLocation,
        String jobDescription,
        String requirements,
        String contactDetail
    ) {
        this.title = title;
        this.domainField = domainField;
        this.workLocation = workLocation;
        this.jobDescription = jobDescription;
        this.requirements = requirements;
        this.contactDetail = contactDetail;
    }

    public void publish() {
        publishStatus = PublishStatus.PUBLISHED;
    }

    public boolean isPublished() {
        return publishStatus == PublishStatus.PUBLISHED;
    }
}
