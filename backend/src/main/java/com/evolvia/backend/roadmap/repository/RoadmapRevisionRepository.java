package com.evolvia.backend.roadmap.repository;

import com.evolvia.backend.roadmap.entity.RoadmapRevision;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RoadmapRevisionRepository extends JpaRepository<RoadmapRevision, UUID> {

    List<RoadmapRevision> findByOriginalRoadmapIdOrderByArchivedAtDesc(UUID originalRoadmapId);
}

