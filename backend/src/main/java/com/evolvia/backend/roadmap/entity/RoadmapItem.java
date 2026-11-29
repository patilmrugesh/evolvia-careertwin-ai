package com.evolvia.backend.roadmap.entity;

import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.assessment.entity.AssessmentAttempt;
import com.evolvia.backend.career.entity.Skill;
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
@Table(name = "roadmap_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class RoadmapItem {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "roadmap_id", nullable = false, updatable = false)
    private Roadmap roadmap;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false, updatable = false)
    private Skill skill;

    @Column(name = "position", nullable = false)
    private Integer position;

    @Enumerated(EnumType.STRING)
    @Column(name = "task_type", nullable = false, length = 30)
    private TaskType taskType;

    @Column(name = "title", nullable = false, length = 300)
    private String title;

    @Column(name = "objective", nullable = false, columnDefinition = "TEXT")
    private String objective;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private LearningTaskStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resource_id")
    private LearningResource resource;

    @Column(name = "estimated_minutes", nullable = false)
    private Integer estimatedMinutes;

    @Column(name = "week_number", nullable = false)
    private Integer weekNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "evidence_status", nullable = false, length = 20)
    private EvidenceStatus evidenceStatus;

    @Column(name = "measured_score", precision = 5, scale = 2)
    private BigDecimal measuredScore;

    @Column(name = "required_level", nullable = false, precision = 5, scale = 2)
    private BigDecimal requiredLevel;

    @Column(name = "gap", precision = 5, scale = 2)
    private BigDecimal gap;

    @Column(name = "priority", precision = 8, scale = 2)
    private BigDecimal priority;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_attempt_id")
    private AssessmentAttempt sourceAttempt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public void updateStatus(LearningTaskStatus newStatus, String notes) {
        this.status = newStatus;
        if (notes != null) {
            this.notes = notes;
        }
        if (isCompletedStatus(newStatus)) {
            if (this.completedAt == null) {
                this.completedAt = Instant.now();
            }
        } else {
            this.completedAt = null;
        }
    }

    public static boolean isCompletedStatus(LearningTaskStatus status) {
        return status == LearningTaskStatus.READY_FOR_REASSESSMENT
                || status == LearningTaskStatus.REQUIREMENT_MET;
    }

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (status == null) {
            status = LearningTaskStatus.NOT_STARTED;
        }
    }
}

