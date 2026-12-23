package com.example.internship.entity;

import com.example.internship.entity.enums.OrgType;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/// Host organization registered as a company.
@Entity
@PrimaryKeyJoinColumn(name = "host_org_id")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Company extends HostOrganization {

    private String taxCode;

    public Company(
        String orgCode,
        String orgName,
        String address,
        String contactInfo,
        boolean verified,
        String taxCode
    ) {
        super(orgCode, orgName, OrgType.COMPANY, address, contactInfo, verified);
        this.taxCode = taxCode;
    }
}
