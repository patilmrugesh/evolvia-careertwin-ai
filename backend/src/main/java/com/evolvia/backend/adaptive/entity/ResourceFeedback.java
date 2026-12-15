package com.evolvia.backend.adaptive.entity;

import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.competency.entity.ConceptGranularity;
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

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "resource_feedback")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class ResourceFeedback {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "curated_resource_id")
    private LearningResource curatedResource;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "discovered_resource_id")
    private DiscoveredResource discoveredResource;

    @Enumerated(EnumType.STRING)
    @Column(name = "rating", nullable = false, length = 20)
    private FeedbackRating rating;

    @Column(name = "comment", length = 500)
    private String comment;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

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
    }

    public UUID resourceId() {
        return curatedResource != null ? curatedResource.getId() : discoveredResource.getId();
    }

    public UUID conceptId() {
        return switch (granularity) {
            case SKILL -> skill.getId();
            case TOPIC -> topic.getId();
            case SUBTOPIC -> subtopic.getId();
        };
    }

    public void revise(FeedbackRating newRating, String newComment, boolean active) {
        this.rating = newRating;
        this.comment = newComment;
        this.active = active;
        this.updatedAt = Instant.now();
    }
}
