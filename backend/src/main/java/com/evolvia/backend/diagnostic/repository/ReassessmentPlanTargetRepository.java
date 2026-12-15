package com.evolvia.backend.diagnostic.repository;

import com.evolvia.backend.diagnostic.entity.ReassessmentPlanTarget;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReassessmentPlanTargetRepository extends JpaRepository<ReassessmentPlanTarget, UUID> {

    @EntityGraph(attributePaths = {"skill", "topic", "topic.skill", "subtopic", "subtopic.topic", "subtopic.skill"})
    List<ReassessmentPlanTarget> findByPlanIdOrderByTargetOrderAsc(UUID planId);
}
