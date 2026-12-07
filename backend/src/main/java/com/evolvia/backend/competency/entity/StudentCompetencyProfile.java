package com.evolvia.backend.competency.entity;

import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.taxonomy.entity.SkillSubtopic;
import com.evolvia.backend.taxonomy.entity.SkillTopic;
import com.evolvia.backend.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Entity
@Table(name = "student_competency_profiles")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentCompetencyProfile {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "granularity", nullable = false, length = 20)
    private ConceptGranularity granularity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "skill_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Skill skill;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "topic_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private SkillTopic topic;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subtopic_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private SkillSubtopic subtopic;

    @Column(name = "proficiency_score", precision = 5, scale = 2)
    private BigDecimal proficiencyScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "evidence_status", nullable = false, length = 30)
    private EvidenceStatus evidenceStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "proficiency_band", nullable = false, length = 30)
    private ProficiencyBand proficiencyBand;

    @Enumerated(EnumType.STRING)
    @Column(name = "trend", nullable = false, length = 30)
    private CompetencyTrend trend;

    @Column(name = "consistency_score", precision = 4, scale = 2)
    private BigDecimal consistencyScore;

    @Column(name = "distinct_question_groups", nullable = false)
    private int distinctQuestionGroups;

    @Column(name = "effective_question_count", nullable = false, precision = 7, scale = 2)
    private BigDecimal effectiveQuestionCount;

    @Column(name = "correct_count", nullable = false)
    private int correctCount;

    @Column(name = "total_answers", nullable = false)
    private int totalAnswers;

    @Column(name = "contributing_attempts", nullable = false)
    private int contributingAttempts;

    @Column(name = "easy_count", nullable = false)
    private int easyCount;

    @Column(name = "medium_count", nullable = false)
    private int mediumCount;

    @Column(name = "hard_count", nullable = false)
    private int hardCount;

    @Column(name = "covered_topics", nullable = false)
    private int coveredTopics;

    @Column(name = "total_topics", nullable = false)
    private int totalTopics;

    @Column(name = "first_assessed_at")
    private Instant firstAssessedAt;

    @Column(name = "last_assessed_at")
    private Instant lastAssessedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "algorithm_version", nullable = false, length = 40)
    private String algorithmVersion;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @PrePersist
    void onCreate() {
        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
        this.updatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public UUID conceptId() {
        return switch (granularity) {
            case SKILL -> skill.getId();
            case TOPIC -> topic.getId();
            case SUBTOPIC -> subtopic.getId();
        };
    }

    public String conceptName() {
        return switch (granularity) {
            case SKILL -> skill.getName();
            case TOPIC -> topic.getName();
            case SUBTOPIC -> subtopic.getName();
        };
    }

    public void applyEstimate(
            BigDecimal proficiencyScore,
            EvidenceStatus evidenceStatus,
            ProficiencyBand proficiencyBand,
            CompetencyTrend trend,
            BigDecimal consistencyScore,
            int distinctQuestionGroups,
            BigDecimal effectiveQuestionCount,
            int correctCount,
            int totalAnswers,
            int contributingAttempts,
            int easyCount,
            int mediumCount,
            int hardCount,
            int coveredTopics,
            int totalTopics,
            Instant firstAssessedAt,
            Instant lastAssessedAt,
            String algorithmVersion) {
        this.proficiencyScore = proficiencyScore;
        this.evidenceStatus = evidenceStatus;
        this.proficiencyBand = proficiencyBand;
        this.trend = trend;
        this.consistencyScore = consistencyScore;
        this.distinctQuestionGroups = distinctQuestionGroups;
        this.effectiveQuestionCount = effectiveQuestionCount;
        this.correctCount = correctCount;
        this.totalAnswers = totalAnswers;
        this.contributingAttempts = contributingAttempts;
        this.easyCount = easyCount;
        this.mediumCount = mediumCount;
        this.hardCount = hardCount;
        this.coveredTopics = coveredTopics;
        this.totalTopics = totalTopics;
        this.firstAssessedAt = firstAssessedAt;
        this.lastAssessedAt = lastAssessedAt;
        this.algorithmVersion = algorithmVersion;
    }
}
