package com.evolvia.backend.adaptive.entity;

import com.evolvia.backend.career.entity.CareerRole;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.competency.entity.ConceptGranularity;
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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "adaptive_strategy_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class AdaptiveStrategyHistory {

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

    @Column(name = "algorithm_version", nullable = false, length = 40)
    private String algorithmVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "selected_strategy", nullable = false, length = 40)
    private LearningStrategy selectedStrategy;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_strategy", length = 40)
    private LearningStrategy previousStrategy;

    @Column(name = "adaptation_reason_code", nullable = false, length = 64)
    private String adaptationReasonCode;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "reason_params", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> reasonParams;

    @Column(name = "cycle_number", nullable = false)
    private int cycleNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_reassessment_plan_id")
    private ReassessmentPlan sourceReassessmentPlan;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (reasonParams == null) {
            reasonParams = Map.of();
        }
    }

    public UUID conceptId() {
        return switch (granularity) {
            case SKILL -> skill.getId();
            case TOPIC -> topic.getId();
            case SUBTOPIC -> subtopic.getId();
        };
    }
}
