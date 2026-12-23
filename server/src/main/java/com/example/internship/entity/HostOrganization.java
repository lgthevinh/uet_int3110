package com.example.internship.entity;

import com.example.internship.entity.enums.OrgType;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/// Organization that can host interns.
@Entity
@Inheritance(strategy = InheritanceType.JOINED)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class HostOrganization {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String orgCode;
    private String orgName;

    @Enumerated(EnumType.STRING)
    private OrgType orgType;

    private String address;
    private String contactInfo;

    @Column(name = "is_verified")
    private boolean verified;

    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    @Column(insertable = false, updatable = false)
    private Instant updatedAt;

    public HostOrganization(
        String orgCode,
        String orgName,
        OrgType orgType,
        String address,
        String contactInfo,
        boolean verified
    ) {
        this.orgCode = orgCode;
        this.orgName = orgName;
        this.orgType = orgType;
        this.address = address;
        this.contactInfo = contactInfo;
        this.verified = verified;
    }
}
