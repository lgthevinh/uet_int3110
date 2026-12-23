package com.example.internship.dto;

import com.example.internship.entity.InternshipPosition;

/// Published position; `remainingCapacity` is null when unlimited.
public record PositionSummary(
    Long positionId,
    Long hostOrgId,
    String title,
    String hostOrgName,
    String jobDescription,
    String requirements,
    String workLocation,
    String contactDetail,
    Long remainingCapacity
) {

    public static PositionSummary from(InternshipPosition position, Long remainingCapacity) {
        return new PositionSummary(
            position.getId(),
            position.getHostOrg().getId(),
            position.getTitle(),
            position.getHostOrg().getOrgName(),
            position.getJobDescription(),
            position.getRequirements(),
            position.getWorkLocation(),
            position.getContactDetail(),
            remainingCapacity
        );
    }
}
