package com.evolvia.backend.roadmap.dto;

import com.evolvia.backend.roadmap.entity.GenerationBasis;
import com.evolvia.backend.roadmap.entity.RoadmapStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record RoadmapSummaryResponse(
        UUID id,
        UUID roleId,
        String roleName,
        RoadmapStatus status,
        GenerationBasis generationBasis,
        Integer totalTasks,
        Integer completedTasks,
        BigDecimal completionPercent,
        Integer weeklyHours,
        String preferredFormat,
        Instant generatedAt,
        Instant evidenceSnapshotAt,
        boolean outdatedEvidence,
        Instant latestEvidenceAt
) {}

