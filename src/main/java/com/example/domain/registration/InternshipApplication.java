package com.example.domain.registration;

import com.example.domain.internship.InternshipPosition;
import com.example.domain.internship.InternshipRound;
import com.example.domain.user.Account;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/// A student's registration for one round: either ranked preferences or a self-contacted organization,
/// plus the attached documents.
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "round_id"}))
public class InternshipApplication {

    public enum Status { SUBMITTED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Account student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private InternshipRound round;

    @Enumerated(EnumType.STRING)
    private Status status;

    private String selfContactOrganization;

    @Column(length = 2000)
    private String selfContactDescription;

    private Instant submittedAt;

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("priority")
    private List<InternshipPreference> preferences = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "application_document")
    private List<ApplicationDocument> documents = new ArrayList<>();

    protected InternshipApplication() {
    }

    public InternshipApplication(Account student, InternshipRound round,
                                 String selfContactOrganization, String selfContactDescription) {
        this.student = student;
        this.round = round;
        this.selfContactOrganization = selfContactOrganization;
        this.selfContactDescription = selfContactDescription;
    }

    public void addPreference(InternshipPosition position, int priority) {
        preferences.add(new InternshipPreference(this, position, priority));
    }

    public void addDocument(ApplicationDocument document) {
        documents.add(document);
    }

    public boolean isSelfContact() {
        return selfContactOrganization != null && !selfContactOrganization.isBlank();
    }

    /// Marks the application as received for processing.
    public void submit(Instant now) {
        this.status = Status.SUBMITTED;
        this.submittedAt = now;
    }

    public Long getId() {
        return id;
    }

    public Account getStudent() {
        return student;
    }

    public InternshipRound getRound() {
        return round;
    }

    public Status getStatus() {
        return status;
    }

    public String getSelfContactOrganization() {
        return selfContactOrganization;
    }

    public String getSelfContactDescription() {
        return selfContactDescription;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public List<InternshipPreference> getPreferences() {
        return preferences;
    }

    public List<ApplicationDocument> getDocuments() {
        return documents;
    }
}
