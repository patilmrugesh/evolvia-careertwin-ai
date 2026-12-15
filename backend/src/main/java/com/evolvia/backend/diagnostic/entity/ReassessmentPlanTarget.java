package com.evolvia.backend.diagnostic.entity;

import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.competency.entity.ConceptGranularity;
import com.evolvia.backend.taxonomy.entity.SkillSubtopic;
import com.evolvia.backend.taxonomy.entity.SkillTopic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "reassessment_plan_targets")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class ReassessmentPlanTarget {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private ReassessmentPlan plan;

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

    @Column(name = "target_order", nullable = false)
    private int targetOrder;

    @Column(name = "priority_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal priorityScore;

    @Column(name = "reason_code", nullable = false, length = 64)
    private String reasonCode;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "reason_params", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> reasonParams;

    @Column(name = "allocated_question_count", nullable = false)
    private int allocatedQuestionCount;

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

    public void updateAllocatedQuestionCount(int count) {
        this.allocatedQuestionCount = count;
    }

    public void recordAfterOutcome(BigDecimal afterProficiency, EvidenceStatus afterStatus) {
        this.afterProficiency = afterProficiency;
        this.afterEvidenceStatus = afterStatus;
    }
}
