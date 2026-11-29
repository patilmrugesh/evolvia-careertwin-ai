package com.evolvia.backend.roadmap.dto;

import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.roadmap.entity.LearningTaskStatus;
import com.evolvia.backend.roadmap.entity.TaskType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record RoadmapItemResponse(
        UUID id,
        UUID skillId,
        String skillName,
        String skillCategory,
        Integer position,
        TaskType taskType,
        String title,
        String objective,
        LearningTaskStatus status,
        Integer estimatedMinutes,
        Integer weekNumber,
        EvidenceStatus evidenceStatus,
        BigDecimal measuredScore,
        BigDecimal requiredLevel,
        BigDecimal gap,
        BigDecimal priority,
        UUID sourceAttemptId,
        Instant completedAt,
        String notes,
        LearningResourceSummaryDto resource
) {}

