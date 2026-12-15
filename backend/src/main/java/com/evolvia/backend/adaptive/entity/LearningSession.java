package com.evolvia.backend.adaptive.entity;

import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.career.entity.CareerRole;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.competency.entity.ConceptGranularity;
import com.evolvia.backend.diagnostic.entity.ReassessmentPlan;
import com.evolvia.backend.roadmap.entity.LearningResource;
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
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "learning_sessions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class LearningSession {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id")
    private CareerRole role;

    @Enumerated(EnumType.STRING)
    @Column(name = "granularity", nullable = false, length = 20)
    private ConceptGranularity granularity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "skill_id")
    private Skill skill;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "topic_id")
    private SkillTopic topic;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subtopic_id")
    private SkillSubtopic subtopic;

    @Column(name = "client_request_id", length = 64)
    private String clientRequestId;

    @Enumerated(EnumType.STRING)
    @Column(name = "selected_strategy", nullable = false, length = 40)
    private LearningStrategy selectedStrategy;

    @Column(name = "strategy_algorithm_version", nullable = false, length = 40)
    private String strategyAlgorithmVersion;

    @Column(name = "strategy_explanation", nullable = false, columnDefinition = "TEXT")
    private String strategyExplanation;

    @Column(name = "learning_objective", nullable = false, columnDefinition = "TEXT")
    private String learningObjective;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "curated_resource_id")
    private LearningResource curatedResource;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "discovered_resource_id")
    private DiscoveredResource discoveredResource;

    @Column(name = "resource_title_snapshot", length = 300)
    private String resourceTitleSnapshot;

    @Column(name = "resource_url_snapshot", columnDefinition = "TEXT")
    private String resourceUrlSnapshot;

    @Column(name = "resource_provider_snapshot", length = 100)
    private String resourceProviderSnapshot;

    @Column(name = "available_minutes", nullable = false)
    private int availableMinutes;

    @Column(name = "reported_minutes")
    private Integer reportedMinutes;

    @Column(name = "practice_notes", columnDefinition = "TEXT")
    private String practiceNotes;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private LearningSessionStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "linked_reassessment_plan_id")
    private ReassessmentPlan linkedReassessmentPlan;

    @Column(name = "before_proficiency", precision = 5, scale = 2)
    private BigDecimal beforeProficiency;

    @Enumerated(EnumType.STRING)
    @Column(name = "before_evidence_status", length = 30)
    private EvidenceStatus beforeEvidenceStatus;

    @Column(name = "after_proficiency", precision = 5, scale = 2)
    private BigDecimal afterProficiency;

    @Enumerated(EnumType.STRING)
    @Column(name = "after_evidence_status", length = 30)
    private EvidenceStatus afterEvidenceStatus;

    @Column(name = "next_action_code", length = 64)
    private String nextActionCode;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
        if (status == null) {
            status = LearningSessionStatus.PLANNED;
        }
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

    public void updateProgress(LearningSessionStatus newStatus, Integer reportedMinutes, String practiceNotes) {
        this.status = newStatus;
        if (reportedMinutes != null) {
            this.reportedMinutes = reportedMinutes;
        }
        if (practiceNotes != null) {
            this.practiceNotes = practiceNotes;
        }
        this.updatedAt = Instant.now();
        if (newStatus == LearningSessionStatus.COMPLETED && this.completedAt == null) {
            this.completedAt = Instant.now();
        }
    }

    public void linkReassessmentPlan(ReassessmentPlan plan) {
        this.linkedReassessmentPlan = plan;
        this.updatedAt = Instant.now();
    }

    public void recordOutcome(BigDecimal afterProficiency, EvidenceStatus afterStatus, String nextActionCode) {
        this.afterProficiency = afterProficiency;
        this.afterEvidenceStatus = afterStatus;
        this.nextActionCode = nextActionCode;
        this.updatedAt = Instant.now();
    }
}
