package com.evolvia.backend.competency.repository;

import com.evolvia.backend.competency.entity.CompetencyProcessingLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface CompetencyProcessingLogRepository extends JpaRepository<CompetencyProcessingLog, UUID> {

    @Modifying
    @Query(value = """
            INSERT INTO competency_processing_log (attempt_id, algorithm_version, processed_at)
            VALUES (:attemptId, :algorithmVersion, :processedAt)
            ON CONFLICT (attempt_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("attemptId") UUID attemptId,
            @Param("algorithmVersion") String algorithmVersion,
            @Param("processedAt") Instant processedAt);

    @Query("""
            SELECT DISTINCT a.user.id FROM AssessmentAttempt a
            WHERE a.status = com.evolvia.backend.assessment.entity.AttemptStatus.SUBMITTED
              AND NOT EXISTS (
                  SELECT 1 FROM CompetencyProcessingLog l WHERE l.attemptId = a.id
              )
            """)
    List<UUID> findUserIdsWithUnprocessedSubmittedAttempts();

    @Modifying
    @Query(value = """
            DELETE FROM competency_processing_log
            WHERE attempt_id IN (SELECT id FROM assessment_attempts WHERE user_id = :userId)
            """, nativeQuery = true)
    void deleteByUserId(@Param("userId") UUID userId);
}
