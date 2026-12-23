package com.example.internship.entity;

import com.example.internship.dto.SelfFoundData;
import com.example.internship.dto.SupplementData;
import com.example.internship.entity.enums.ApplicationStatus;
import com.example.internship.entity.enums.RegistrationMode;
import com.example.internship.entity.enums.Verification;
import com.example.internship.exception.BusinessRuleException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/// Registration of a student for one round.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InternshipApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String applicationCode;

    @ManyToOne(fetch = FetchType.LAZY)
    private InternshipRound round;

    @ManyToOne(fetch = FetchType.LAZY)
    private Student student;

    @Enumerated(EnumType.STRING)
    private RegistrationMode registrationMode;

    private String selfFoundOrgName;
    private String selfFoundPosition;
    private String selfFoundAddress;
    private String selfFoundContact;
    private Instant submittedAt;

    @Enumerated(EnumType.STRING)
    private ApplicationStatus status;

    @Column(columnDefinition = "text")
    private String supplementNote;

    @Column(columnDefinition = "text")
    private String note;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private InternshipCoordinator reviewedBy;

    private Instant reviewedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    private HostOrganization verifiedOrg;

    @Enumerated(EnumType.STRING)
    private Verification verification;

    private Instant supplementedAt;

    @Column(insertable = false, updatable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("priorityOrder")
    private List<InternshipPreference> preferences = new ArrayList<>();

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<ApplicationAttachment> attachments = new ArrayList<>();

    public InternshipApplication(
        Student student,
        InternshipRound round,
        RegistrationMode mode,
        SelfFoundData selfFound,
        String note
    ) {
        this.applicationCode = student.getStudentCode() + "-" + round.getId();
        this.student = student;
        this.round = round;
        this.registrationMode = mode;
        this.note = note;
        if (selfFound != null) {
            changeSelfFound(selfFound);
        }
    }

    public void addPreference(InternshipPosition position, int priority) {
        preferences.add(new InternshipPreference(this, position, priority));
    }

    public void addAttachment(ApplicationAttachment attachment) {
        attachment.setApplication(this);
        attachments.add(attachment);
    }

    public void submit(Instant at) {
        status = ApplicationStatus.SUBMITTED;
        submittedAt = at;
    }

    public void requestSupplement(String note, InternshipCoordinator reviewer, Instant at) {
        if (status != ApplicationStatus.SUBMITTED && status != ApplicationStatus.UNDER_REVIEW) {
            throw new BusinessRuleException("A supplement cannot be requested for a " + status + " application");
        }
        status = ApplicationStatus.SUPPLEMENT_REQUIRED;
        supplementNote = note;
        reviewedBy = reviewer;
        reviewedAt = at;
    }

    public void submitSupplement(SupplementData data, Instant at) {
        if (status != ApplicationStatus.SUPPLEMENT_REQUIRED) {
            throw new BusinessRuleException("No supplement has been requested");
        }
        if (data.changes() != null) {
            if (!isSelfFound()) {
                throw new BusinessRuleException("Only self-found applications can change the organization");
            }
            changeSelfFound(data.changes());
        }
        if (data.note() != null) {
            note = data.note();
        }
        status = ApplicationStatus.UNDER_REVIEW;
        supplementedAt = at;
    }

    public boolean isSelfFound() {
        return registrationMode == RegistrationMode.SELF_FOUND;
    }

    // A changed organization has to be verified again.
    private void changeSelfFound(SelfFoundData data) {
        selfFoundOrgName = data.orgName();
        selfFoundPosition = data.position();
        selfFoundAddress = data.address();
        selfFoundContact = data.contact();
        verification = Verification.PENDING;
        verifiedOrg = null;
    }
}
