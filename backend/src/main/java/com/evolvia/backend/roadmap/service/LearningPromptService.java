package com.evolvia.backend.roadmap.service;

import com.evolvia.backend.assessment.dto.EvidenceStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Deterministic, template-based AI tutoring prompt generator.
 *
 * <p>Privacy & safety invariants:
 * <ul>
 *   <li>No external LLM API calls or keys required.</li>
 *   <li>No personal identifiers (student name, email, college, branch).</li>
 *   <li>No assessment questions or answer keys.</li>
 *   <li>No fabricated misconceptions beyond measured skill-level evidence.</li>
 * </ul>
 */
@Service
public class LearningPromptService {

    public static final String PROMPT_DISCLAIMER =
            "Personalized, template-generated AI tutoring prompt. Copy and paste into ChatGPT or your preferred AI learning assistant. No personal identifiers or assessment answer keys are included.";

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneOffset.UTC);

    public String buildPrompt(
            String roleName,
            String skillName,
            String learningObjective,
            EvidenceStatus evidenceStatus,
            BigDecimal measuredScore,
            BigDecimal requiredLevel,
            List<String> strengths,
            List<String> weaknesses,
            String preferredFormat,
            Instant assessedAt
    ) {
        String levelSummary;
        if (evidenceStatus == EvidenceStatus.MEASURED && measuredScore != null) {
            String datePart = assessedAt != null ? " (assessed on " + DATE_FORMATTER.format(assessedAt) + " UTC)" : "";
            levelSummary = String.format(
                    "Current validated skill score: %s%% vs target %s%%%s.",
                    measuredScore.stripTrailingZeros().toPlainString(),
                    requiredLevel.stripTrailingZeros().toPlainString(),
                    datePart
            );
        } else {
            levelSummary = String.format(
                    "Current skill status: Unassessed (no validated score yet; target proficiency for this role is %s%%). Treat my starting level as diagnostic and verify fundamentals first.",
                    requiredLevel.stripTrailingZeros().toPlainString()
            );
        }

        String strengthsText = (strengths == null || strengths.isEmpty())
                ? "None established yet via validated assessments."
                : String.join(", ", strengths);

        String weaknessesText = (weaknesses == null || weaknesses.isEmpty())
                ? "None identified from validated assessments yet."
                : String.join(", ", weaknesses);

        String formatGuidance = (preferredFormat != null && !preferredFormat.isBlank())
                ? "Preferred learning style: " + preferredFormat.trim() + "."
                : "Preferred learning style: Clear conceptual explanations paired with hands-on exercises.";

        return """
                You are an adaptive technical tutor helping an engineering student prepare for the %s career path.

                [Learning Context]
                - Target Skill: %s
                - Learning Objective: %s
                - %s
                - Existing Validated Strengths in Role: %s
                - Measured Skill Gaps in Role: %s
                - %s

                [Tutoring Instructions]
                Please guide me interactively through %s by following these steps:
                1. Teach from my current knowledge level shown above without assuming mastery of unverified topics.
                2. Explain core concepts using concrete, practical examples relevant to %s.
                3. Provide progressively challenging exercises (starting from foundational checks and building toward applied tasks).
                4. Wait for my independent attempt on each exercise before revealing the solution.
                5. Identify misconceptions directly from my submitted answers and reasoning.
                6. Adapt your explanations and follow-up examples based on the mistakes I make.
                7. Finish with 2-3 practical mini-challenges I can build or trace to prepare for reassessment.

                Start by briefly checking my baseline understanding of %s with one focused diagnostic question."""
                .formatted(
                        roleName,
                        skillName,
                        learningObjective,
                        levelSummary,
                        strengthsText,
                        weaknessesText,
                        formatGuidance,
                        skillName,
                        roleName,
                        skillName
                );
    }

    public String buildAdaptivePrompt(
            String roleName,
            String conceptName,
            String parentSkillName,
            String learningObjective,
            String strategyName,
            String strategyExplanation,
            EvidenceStatus evidenceStatus,
            BigDecimal proficiencyScore,
            List<String> possibleMisconceptions,
            List<String> weakPrerequisites,
            int priorSessionsCount,
            int availableMinutes
    ) {
        String evidenceLine = (evidenceStatus == EvidenceStatus.MEASURED && proficiencyScore != null)
                ? String.format("Estimated proficiency: %s%% (evidence status: MEASURED).", proficiencyScore.stripTrailingZeros().toPlainString())
                : String.format("Evidence status: %s (treat baseline as diagnostic; do not assume mastery).", evidenceStatus);

        String misconceptionsLine = (possibleMisconceptions == null || possibleMisconceptions.isEmpty())
                ? "None confirmed across >=2 independent question groups."
                : String.join("; ", possibleMisconceptions);

        String prereqLine = (weakPrerequisites == null || weakPrerequisites.isEmpty())
                ? "None flagged."
                : String.join(", ", weakPrerequisites);

        return """
                [External AI Tutor Prompt — Copy into your preferred AI assistant]
                You are an adaptive technical tutor helping an engineering student prepare for %s.

                [Target Concept & Evidence]
                - Skill / Concept: %s (%s)
                - Learning Objective: %s
                - %s
                - Validated Possible Misconceptions: %s
                - Prerequisite Gaps: %s
                - Prior Completed Learning Attempts on Concept: %d
                - Available Study Time: %d minutes

                [Selected Learning Strategy: %s]
                - Strategy Rationale: %s

                [Tutoring Protocol]
                1. Follow the selected learning strategy above within the %d-minute budget.
                2. Explain concepts progressively, starting from prerequisites if any are listed.
                3. Provide concrete examples and ask me to attempt each exercise before showing solutions.
                4. Give targeted feedback on my reasoning and watch for the misconceptions listed above.
                5. End with a short self-check to confirm readiness for reassessment.

                Note: This prompt is generated for an external AI tutor and contains no personal identifiers or assessment answer keys."""
                .formatted(
                        roleName != null ? roleName : "Software Engineering",
                        conceptName,
                        parentSkillName != null ? parentSkillName : conceptName,
                        learningObjective,
                        evidenceLine,
                        misconceptionsLine,
                        prereqLine,
                        priorSessionsCount,
                        availableMinutes,
                        strategyName,
                        strategyExplanation,
                        availableMinutes
                );
    }
}

