package com.evolvia.backend.adaptive.repository;

import com.evolvia.backend.adaptive.entity.DiscoveredResourceConcept;
import com.evolvia.backend.competency.entity.ConceptGranularity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface DiscoveredResourceConceptRepository extends JpaRepository<DiscoveredResourceConcept, UUID> {

    @Query("""
            SELECT drc FROM DiscoveredResourceConcept drc
            JOIN FETCH drc.discoveredResource dr
            WHERE dr.active = true AND dr.expiresAt > :now
              AND drc.granularity = :granularity
              AND (drc.skill.id = :conceptId OR drc.topic.id = :conceptId OR drc.subtopic.id = :conceptId)
            ORDER BY drc.relevanceScore DESC
            """)
    List<DiscoveredResourceConcept> findActiveForConcept(
            @Param("granularity") ConceptGranularity granularity,
            @Param("conceptId") UUID conceptId,
            @Param("now") Instant now);

    @Query("""
            SELECT drc FROM DiscoveredResourceConcept drc
            JOIN FETCH drc.discoveredResource dr
            WHERE dr.active = true AND dr.expiresAt > :now
              AND (drc.skill.id = :skillId OR drc.topic.id IN :topicIds)
            ORDER BY drc.relevanceScore DESC
            """)
    List<DiscoveredResourceConcept> findActiveForSkillOrTopics(
            @Param("skillId") UUID skillId,
            @Param("topicIds") List<UUID> topicIds,
            @Param("now") Instant now);
}
