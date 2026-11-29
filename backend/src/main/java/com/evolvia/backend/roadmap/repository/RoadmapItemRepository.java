package com.evolvia.backend.roadmap.repository;

import com.evolvia.backend.roadmap.entity.RoadmapItem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoadmapItemRepository extends JpaRepository<RoadmapItem, UUID> {

    @Query("""
            SELECT ri FROM RoadmapItem ri
            JOIN FETCH ri.skill
            LEFT JOIN FETCH ri.resource
            LEFT JOIN FETCH ri.sourceAttempt
            WHERE ri.roadmap.id = :roadmapId
            ORDER BY ri.position ASC
            """)
    List<RoadmapItem> findDetailedByRoadmapIdOrderByPositionAsc(@Param("roadmapId") UUID roadmapId);

    @EntityGraph(attributePaths = {"roadmap", "skill", "resource"})
    Optional<RoadmapItem> findByIdAndRoadmapId(UUID id, UUID roadmapId);
}

