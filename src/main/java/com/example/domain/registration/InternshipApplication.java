package com.example.domain.registration;

import com.example.domain.internship.InternshipPosition;
import com.example.domain.internship.InternshipRound;
import com.example.domain.user.Student;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/// A student's registration for one round: ranked preferences or a self-found organization, plus attachments.
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"round_id", "student_id"}))
public class InternshipApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String applicationCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "round_id", nullable = false)
    private InternshipRound round;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private RegistrationMode registrationMode;

    @Column(length = 200)
    private String selfFoundOrgName;

    @Column(length = 160)
    private String selfFoundPosition;

    @Column(length = 300)
    private String selfFoundAddress;

    @Column(length = 255)
    private String selfFoundContact;

    @Column(nullable = false)
    private Instant submittedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ApplicationStatus status;

    @Column(columnDefinition = "TEXT")
    private String supplementNote;

    @Column(columnDefinition = "TEXT")
    private String note;

    private Instant reviewedAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("priorityOrder")
    private List<InternshipPreference> preferences = new ArrayList<>();

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ApplicationAttachment> attachments = new ArrayList<>();

    protected InternshipApplication() {
    }

    /// New application of `student`; the mode is SELF_FOUND when a self-found organization name is given.
    public InternshipApplication(Student student, InternshipRound round, String selfFoundOrgName,
                                 String selfFoundPosition, String selfFoundAddress, String selfFoundContact) {
        this.student = student;
        this.round = round;
        this.applicationCode = round.getRoundCode() + "-" + student.getStudentCode();
        boolean selfFound = selfFoundOrgName != null && !selfFoundOrgName.isBlank();
        this.registrationMode = selfFound ? RegistrationMode.SELF_FOUND : RegistrationMode.PREFERENCE;
        this.selfFoundOrgName = selfFoundOrgName;
        this.selfFoundPosition = selfFoundPosition;
        this.selfFoundAddress = selfFoundAddress;
        this.selfFoundContact = selfFoundContact;
    }

    public void addPreference(InternshipPosition position, int priorityOrder) {
        preferences.add(new InternshipPreference(this, position, applicationCode + "-" + priorityOrder, priorityOrder));
    }

    public void addAttachment(ApplicationAttachment attachment) {
        attachment.setApplication(this);
        attachments.add(attachment);
    }

    /// Marks the application as received for processing.
    public void submit(Instant at) {
        this.status = ApplicationStatus.SUBMITTED;
        this.submittedAt = at;
    }

    public boolean isSelfFound() {
        return registrationMode == RegistrationMode.SELF_FOUND;
    }

    public Long getId() {
        return id;
    }

    public String getApplicationCode() {
        return applicationCode;
    }

    public InternshipRound getRound() {
        return round;
    }

    public Student getStudent() {
        return student;
    }

    public RegistrationMode getRegistrationMode() {
        return registrationMode;
    }

    public String getSelfFoundOrgName() {
        return selfFoundOrgName;
    }

    public String getSelfFoundPosition() {
        return selfFoundPosition;
    }

    public String getSelfFoundAddress() {
        return selfFoundAddress;
    }

    public String getSelfFoundContact() {
        return selfFoundContact;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public String getSupplementNote() {
        return supplementNote;
    }

    public String getNote() {
        return note;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public List<InternshipPreference> getPreferences() {
        return preferences;
    }

    public List<ApplicationAttachment> getAttachments() {
        return attachments;
    }
}
