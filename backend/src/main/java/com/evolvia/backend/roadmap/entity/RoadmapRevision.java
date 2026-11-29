package com.evolvia.backend.roadmap.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "roadmap_revisions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class RoadmapRevision {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "original_roadmap_id", nullable = false, updatable = false)
    private Roadmap originalRoadmap;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "superseded_by_roadmap_id")
    private Roadmap supersededByRoadmap;

    @Column(name = "archived_at", nullable = false, updatable = false)
    private Instant archivedAt;

    @Column(name = "archived_reason", nullable = false, length = 100)
    private String archivedReason;

    @Column(name = "completed_tasks", nullable = false)
    private Integer completedTasks;

    @Column(name = "total_tasks", nullable = false)
    private Integer totalTasks;

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (archivedAt == null) {
            archivedAt = Instant.now();
        }
    }
}

