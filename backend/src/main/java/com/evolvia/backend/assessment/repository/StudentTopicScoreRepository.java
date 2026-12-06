package com.evolvia.backend.assessment.repository;

import com.evolvia.backend.assessment.entity.StudentTopicScore;
import com.evolvia.backend.assessment.entity.StudentTopicScoreId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface StudentTopicScoreRepository extends JpaRepository<StudentTopicScore, StudentTopicScoreId> {

    @EntityGraph(attributePaths = {"topic", "skill"})
    List<StudentTopicScore> findByIdAttemptIdOrderByTopicDisplayOrderAsc(UUID attemptId);

    @Query("""
            SELECT t FROM StudentTopicScore t
            JOIN FETCH t.topic
            JOIN FETCH t.attempt a
            WHERE a.user.id = :userId
              AND t.skill.id = :skillId
              AND a.status = com.evolvia.backend.assessment.entity.AttemptStatus.SUBMITTED
            ORDER BY a.submittedAt DESC, a.id DESC
            """)
    List<StudentTopicScore> findSubmittedTopicScoresForSkillOrderByLatest(
            @Param("userId") UUID userId,
            @Param("skillId") UUID skillId);
}
