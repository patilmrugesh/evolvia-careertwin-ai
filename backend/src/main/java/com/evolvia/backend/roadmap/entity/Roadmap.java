package com.evolvia.backend.roadmap.entity;

import com.evolvia.backend.career.entity.CareerRole;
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
@Table(name = "roadmaps")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class Roadmap {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false, updatable = false)
    private CareerRole role;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private RoadmapStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "generation_basis", nullable = false, length = 30)
    private GenerationBasis generationBasis;

    @Column(name = "total_tasks", nullable = false)
    private Integer totalTasks;

    @Column(name = "completed_tasks", nullable = false)
    private Integer completedTasks;

    @Column(name = "weekly_hours", nullable = false)
    private Integer weeklyHours;

    @Column(name = "preferred_format", length = 50)
    private String preferredFormat;

    @Column(name = "generated_at", nullable = false, updatable = false)
    private Instant generatedAt;

    @Column(name = "evidence_snapshot_at")
    private Instant evidenceSnapshotAt;

    public void archive() {
        this.status = RoadmapStatus.ARCHIVED;
    }

    public void updateTaskCounts(int totalTasks, int completedTasks) {
        this.totalTasks = totalTasks;
        this.completedTasks = completedTasks;
    }

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (generatedAt == null) {
            generatedAt = Instant.now();
        }
        if (status == null) {
            status = RoadmapStatus.ACTIVE;
        }
    }
}

