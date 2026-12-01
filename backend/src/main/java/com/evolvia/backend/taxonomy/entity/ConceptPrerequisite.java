package com.evolvia.backend.taxonomy.entity;

import com.evolvia.backend.career.entity.Skill;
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

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "concept_prerequisites")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class ConceptPrerequisite {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 20)
    private ConceptType targetType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_skill_id", updatable = false)
    private Skill targetSkill;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_topic_id", updatable = false)
    private SkillTopic targetTopic;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_subtopic_id", updatable = false)
    private SkillSubtopic targetSubtopic;

    @Enumerated(EnumType.STRING)
    @Column(name = "prerequisite_type", nullable = false, length = 20)
    private ConceptType prerequisiteType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prerequisite_skill_id", updatable = false)
    private Skill prerequisiteSkill;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prerequisite_topic_id", updatable = false)
    private SkillTopic prerequisiteTopic;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prerequisite_subtopic_id", updatable = false)
    private SkillSubtopic prerequisiteSubtopic;

    @Enumerated(EnumType.STRING)
    @Column(name = "strength", nullable = false, length = 20)
    private PrerequisiteStrength strength;

    @Column(name = "rationale", nullable = false, length = 300)
    private String rationale;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public UUID resolveTargetId() {
        return switch (targetType) {
            case SKILL -> targetSkill != null ? targetSkill.getId() : null;
            case TOPIC -> targetTopic != null ? targetTopic.getId() : null;
            case SUBTOPIC -> targetSubtopic != null ? targetSubtopic.getId() : null;
        };
    }

    public UUID resolvePrerequisiteId() {
        return switch (prerequisiteType) {
            case SKILL -> prerequisiteSkill != null ? prerequisiteSkill.getId() : null;
            case TOPIC -> prerequisiteTopic != null ? prerequisiteTopic.getId() : null;
            case SUBTOPIC -> prerequisiteSubtopic != null ? prerequisiteSubtopic.getId() : null;
        };
    }
}
