package com.evolvia.backend.assessment.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configurable evidence sufficiency thresholds for skill, topic, and subtopic scoring.
 * Prevents single-question or narrow-topic quizzes from falsely establishing broad mastery.
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.assessment.evidence")
public class AssessmentEvidenceProperties {

    private int skillMinQuestions = 5;
    private double skillMinTopicCoverageRatio = 0.50;
    private int skillMinDistinctDifficulties = 2;
    private int topicMinQuestions = 3;
    private int subtopicMinQuestions = 2;
}
