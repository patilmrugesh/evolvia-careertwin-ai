package com.evolvia.backend.roadmap.dto;

import com.evolvia.backend.roadmap.entity.LearningTaskStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateTaskStatusRequest(
        @NotNull(message = "Task status is required")
        LearningTaskStatus status,

        @Size(max = 1000, message = "Notes must be at most 1000 characters")
        String notes
) {}

