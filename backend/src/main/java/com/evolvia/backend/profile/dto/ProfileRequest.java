package com.evolvia.backend.profile.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Request body for {@code PUT /api/v1/profile}.
 * Ownership ({@code userId}) and timestamps ({@code createdAt}, {@code updatedAt})
 * are never accepted from the client.
 */
public record ProfileRequest(
        @NotBlank(message = "Full name is required")
        @Size(max = 100, message = "Full name must be at most 100 characters")
        String fullName,

        @NotBlank(message = "College is required")
        @Size(max = 200, message = "College must be at most 200 characters")
        String college,

        @NotBlank(message = "Branch is required")
        @Size(max = 120, message = "Branch must be at most 120 characters")
        String branch,

        @NotNull(message = "Academic year is required")
        @Min(value = 1, message = "Academic year must be between 1 and 6")
        @Max(value = 6, message = "Academic year must be between 1 and 6")
        Integer academicYear,

        @NotNull(message = "Interests list is required")
        @Size(max = 15, message = "At most 15 interests are allowed")
        List<@NotBlank(message = "Interest entries must not be blank")
             @Size(max = 100, message = "Each interest must be at most 100 characters") String> interests,

        @NotNull(message = "Self-reported skills list is required")
        @Size(max = 25, message = "At most 25 self-reported skills are allowed")
        List<@NotBlank(message = "Skill entries must not be blank")
             @Size(max = 100, message = "Each skill must be at most 100 characters") String> selfReportedSkills,

        @NotBlank(message = "Career goals are required")
        @Size(max = 2000, message = "Goals must be at most 2000 characters")
        String goals
) {}

