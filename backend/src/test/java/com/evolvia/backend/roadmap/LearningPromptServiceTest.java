package com.evolvia.backend.roadmap;

import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.roadmap.service.LearningPromptService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LearningPromptServiceTest {

    private final LearningPromptService service = new LearningPromptService();

    @Test
    void buildsStructuredPromptWithoutPiiOrAnswerKeys() {
        String prompt = service.buildPrompt(
                "Full Stack Developer",
                "REST",
                "Raise REST from 33.33% toward 70%.",
                EvidenceStatus.MEASURED,
                new BigDecimal("33.33"),
                new BigDecimal("70.00"),
                List.of("Java", "SQL"),
                List.of("REST"),
                "INTERACTIVE",
                Instant.parse("2026-11-30T00:00:00Z")
        );

        assertTrue(prompt.contains("Full Stack Developer"));
        assertTrue(prompt.contains("REST"));
        assertTrue(prompt.contains("33.33%"));
        assertTrue(prompt.contains("70%"));
        assertTrue(prompt.contains("Java, SQL"));
        assertTrue(prompt.contains("INTERACTIVE"));
        assertTrue(prompt.contains("Wait for my independent attempt"));
        assertFalse(prompt.contains("@"));
        assertFalse(prompt.contains("correct_option_id"));
    }

    @Test
    void handlesUnassessedSkillWithoutFabricatingScoreZero() {
        String prompt = service.buildPrompt(
                "AI/ML Engineer",
                "Machine Learning",
                "Assess baseline competency in Machine Learning.",
                EvidenceStatus.UNKNOWN,
                null,
                new BigDecimal("75.00"),
                List.of(),
                List.of(),
                null,
                null
        );

        assertTrue(prompt.contains("Unassessed"));
        assertTrue(prompt.contains("75%"));
        assertFalse(prompt.contains("0%"));
    }
}

