package com.evolvia.backend.profile.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Response body for {@code GET /api/v1/profile} and {@code PUT /api/v1/profile}.
 */
public record ProfileResponse(
        UUID userId,
        String fullName,
        String college,
        String branch,
        Integer academicYear,
        List<String> interests,
        List<String> selfReportedSkills,
        String goals,
        Instant createdAt,
        Instant updatedAt
) {}

