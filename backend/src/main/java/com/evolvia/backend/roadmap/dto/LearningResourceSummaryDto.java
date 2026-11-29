package com.evolvia.backend.roadmap.dto;

import com.evolvia.backend.roadmap.entity.ResourceDifficulty;
import com.evolvia.backend.roadmap.entity.ResourceType;

import java.util.UUID;

public record LearningResourceSummaryDto(
        UUID id,
        String title,
        String topicIdentifier,
        ResourceDifficulty difficulty,
        ResourceType resourceType,
        String provider,
        String url,
        Integer estimatedMinutes,
        String prerequisiteNote
) {}

