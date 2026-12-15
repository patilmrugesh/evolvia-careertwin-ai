package com.evolvia.backend.assessment.entity;

import com.evolvia.backend.career.entity.CareerRole;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.diagnostic.entity.ReassessmentPlan;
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

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "assessment_attempts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class AssessmentAttempt {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id")
    private CareerRole role;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "scope_type", nullable = false, length = 32)
    private AssessmentScopeType scopeType = AssessmentScopeType.COMPREHENSIVE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_skill_id")
    private Skill targetSkill;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_topic_id")
    private SkillTopic targetTopic;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_subtopic_id")
    private SkillSubtopic targetSubtopic;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reassessment_plan_id")
    private ReassessmentPlan reassessmentPlan;

    @Column(name = "requested_question_count")
    private Integer requestedQuestionCount;

    @Column(name = "selection_seed", length = 64)
    private String selectionSeed;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AttemptStatus status;

    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    public void markSubmitted(Instant submittedAt) {
        this.status = AttemptStatus.SUBMITTED;
        this.submittedAt = submittedAt;
    }

    @PrePersist
    void onCreate() {
        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
        if (this.status == null) {
            this.status = AttemptStatus.STARTED;
        }
        if (this.scopeType == null) {
            this.scopeType = this.role != null ? AssessmentScopeType.ROLE : AssessmentScopeType.COMPREHENSIVE;
        }
        if (this.startedAt == null) {
            this.startedAt = Instant.now();
        }
    }

    public UUID resolveScopeId() {
        return switch (scopeType) {
            case COMPREHENSIVE -> null;
            case ROLE -> role != null ? role.getId() : null;
            case SKILL -> targetSkill != null ? targetSkill.getId() : null;
            case TOPIC -> targetTopic != null ? targetTopic.getId() : null;
            case SUBTOPIC -> targetSubtopic != null ? targetSubtopic.getId() : null;
            case TARGETED_REASSESSMENT -> reassessmentPlan != null ? reassessmentPlan.getId() : null;
        };
    }
}

