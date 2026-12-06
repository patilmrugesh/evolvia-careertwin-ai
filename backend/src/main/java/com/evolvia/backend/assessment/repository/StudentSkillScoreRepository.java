package com.evolvia.backend.assessment.repository;

import com.evolvia.backend.assessment.entity.StudentSkillScore;
import com.evolvia.backend.assessment.entity.StudentSkillScoreId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface StudentSkillScoreRepository extends JpaRepository<StudentSkillScore, StudentSkillScoreId> {

    @EntityGraph(attributePaths = {"skill"})
    List<StudentSkillScore> findByIdAttemptIdOrderBySkillNameAsc(UUID attemptId);

    @EntityGraph(attributePaths = {"skill"})
    List<StudentSkillScore> findByIdAttemptIdInOrderBySkillNameAsc(Collection<UUID> attemptIds);

    /**
     * Fetches all sufficiently measured skill scores across SUBMITTED broad-scope
     * (COMPREHENSIVE, ROLE, or sufficiently covered SKILL) attempts for a user,
     * ordered newest-first with deterministic attempt-ID tie-breaking.
     * Narrow TOPIC and SUBTOPIC attempts never overwrite broad skill competency.
     */
    @Query("""
            SELECT s FROM StudentSkillScore s
            JOIN FETCH s.skill
            JOIN FETCH s.attempt a
            WHERE a.user.id = :userId
              AND a.status = com.evolvia.backend.assessment.entity.AttemptStatus.SUBMITTED
              AND s.evidenceStatus = com.evolvia.backend.assessment.dto.EvidenceStatus.MEASURED
              AND a.scopeType IN (
                  com.evolvia.backend.assessment.entity.AssessmentScopeType.COMPREHENSIVE,
                  com.evolvia.backend.assessment.entity.AssessmentScopeType.ROLE,
                  com.evolvia.backend.assessment.entity.AssessmentScopeType.SKILL
              )
            ORDER BY a.submittedAt DESC, a.id DESC
            """)
    List<StudentSkillScore> findSubmittedScoresForUserOrderByLatest(@Param("userId") UUID userId);
}

