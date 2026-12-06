package com.evolvia.backend.assessment.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record SubtopicScoreDto(
        UUID subtopicId,
        UUID topicId,
        UUID skillId,
        String subtopicName,
        BigDecimal score,
        int questionCount,
        int correctCount,
        EvidenceStatus evidenceStatus
) {
}
