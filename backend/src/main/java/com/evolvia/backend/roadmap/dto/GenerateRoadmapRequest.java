package com.evolvia.backend.roadmap.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record GenerateRoadmapRequest(
        @NotNull(message = "Career role ID is required")
        UUID roleId,

        @Min(value = 1, message = "Weekly study hours must be at least 1")
        @Max(value = 80, message = "Weekly study hours must not exceed 80")
        Integer weeklyHours,

        @Size(max = 50, message = "Preferred format must be at most 50 characters")
        String preferredFormat
) {}

