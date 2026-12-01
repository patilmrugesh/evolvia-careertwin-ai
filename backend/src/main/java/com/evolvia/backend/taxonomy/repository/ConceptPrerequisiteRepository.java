package com.evolvia.backend.taxonomy.repository;

import com.evolvia.backend.taxonomy.entity.ConceptPrerequisite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface ConceptPrerequisiteRepository extends JpaRepository<ConceptPrerequisite, UUID> {

    @Query("""
            SELECT cp FROM ConceptPrerequisite cp
            LEFT JOIN FETCH cp.targetSkill
            LEFT JOIN FETCH cp.targetTopic
            LEFT JOIN FETCH cp.targetSubtopic
            LEFT JOIN FETCH cp.prerequisiteSkill
            LEFT JOIN FETCH cp.prerequisiteTopic
            LEFT JOIN FETCH cp.prerequisiteSubtopic
            ORDER BY cp.createdAt ASC, cp.id ASC
            """)
    List<ConceptPrerequisite> findAllWithConcepts();
}
