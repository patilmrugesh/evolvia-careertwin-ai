package com.evolvia.backend.assessment.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record TopicScoreDto(
        UUID topicId,
        UUID skillId,
        String topicName,
        BigDecimal score,
        int questionCount,
        int correctCount,
        EvidenceStatus evidenceStatus
) {
}
