package com.evolvia.backend.roadmap.repository;

import com.evolvia.backend.roadmap.entity.LearningResource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface LearningResourceRepository extends JpaRepository<LearningResource, UUID> {

    @Query("""
            SELECT lr FROM LearningResource lr
            JOIN FETCH lr.skill
            WHERE lr.active = true AND lr.skill.id IN :skillIds
            ORDER BY lr.skill.id ASC, lr.difficulty ASC, lr.id ASC
            """)
    List<LearningResource> findActiveBySkillIds(@Param("skillIds") List<UUID> skillIds);
}

