package com.example.domain.internship;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

/// Organization hosting interns: a company, a university unit or a faculty partner.
@Entity
public class HostOrganization {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String orgCode;

    @Column(nullable = false, length = 200)
    private String orgName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private OrgType orgType;

    @Column(length = 300)
    private String address;

    @Column(length = 255)
    private String contactInfo;

    @Column(name = "is_verified", nullable = false)
    private boolean verified;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    protected HostOrganization() {
    }

    public HostOrganization(String orgCode, String orgName, OrgType orgType, String address, String contactInfo,
                            boolean verified) {
        this.orgCode = orgCode;
        this.orgName = orgName;
        this.orgType = orgType;
        this.address = address;
        this.contactInfo = contactInfo;
        this.verified = verified;
    }

    public Long getId() {
        return id;
    }

    public String getOrgCode() {
        return orgCode;
    }

    public String getOrgName() {
        return orgName;
    }

    public OrgType getOrgType() {
        return orgType;
    }

    public String getAddress() {
        return address;
    }

    public String getContactInfo() {
        return contactInfo;
    }

    public boolean isVerified() {
        return verified;
    }
}
