package com.evolvia.backend.competency.repository;

import com.evolvia.backend.competency.entity.CompetencyProcessingLog;
import com.evolvia.backend.competency.entity.CompetencyProcessingLogId;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface CompetencyProcessingLogRepository extends JpaRepository<CompetencyProcessingLog, CompetencyProcessingLogId> {

    @Query("""
            SELECT DISTINCT a.user.id FROM AssessmentAttempt a
            WHERE a.status = com.evolvia.backend.assessment.entity.AttemptStatus.SUBMITTED
              AND NOT EXISTS (
                  SELECT 1 FROM CompetencyProcessingLog l
                  WHERE l.id.attemptId = a.id
                    AND l.id.algorithmVersion = :algorithmVersion
              )
            """)
    List<UUID> findUserIdsWithUnprocessedSubmittedAttempts(
            @Param("algorithmVersion") String algorithmVersion,
            Pageable pageable);

    @Query("""
            SELECT COUNT(a) > 0 FROM AssessmentAttempt a
            WHERE a.user.id = :userId
              AND a.status = com.evolvia.backend.assessment.entity.AttemptStatus.SUBMITTED
              AND NOT EXISTS (
                  SELECT 1 FROM CompetencyProcessingLog l
                  WHERE l.id.attemptId = a.id
                    AND l.id.algorithmVersion = :algorithmVersion
              )
            """)
    boolean existsUnprocessedSubmittedAttemptForUser(
            @Param("userId") UUID userId,
            @Param("algorithmVersion") String algorithmVersion);

    @Modifying
    @Query(value = """
            DELETE FROM competency_processing_log
            WHERE algorithm_version = :algorithmVersion
              AND attempt_id IN (SELECT id FROM assessment_attempts WHERE user_id = :userId)
            """, nativeQuery = true)
    void deleteByUserIdAndAlgorithmVersion(
            @Param("userId") UUID userId,
            @Param("algorithmVersion") String algorithmVersion);
}
