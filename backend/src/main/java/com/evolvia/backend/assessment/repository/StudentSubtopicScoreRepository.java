package com.evolvia.backend.assessment.repository;

import com.evolvia.backend.assessment.entity.StudentSubtopicScore;
import com.evolvia.backend.assessment.entity.StudentSubtopicScoreId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface StudentSubtopicScoreRepository extends JpaRepository<StudentSubtopicScore, StudentSubtopicScoreId> {

    @EntityGraph(attributePaths = {"subtopic", "topic", "skill"})
    List<StudentSubtopicScore> findByIdAttemptIdOrderBySubtopicDisplayOrderAsc(UUID attemptId);

    @Query("""
            SELECT st FROM StudentSubtopicScore st
            JOIN FETCH st.subtopic
            JOIN FETCH st.attempt a
            WHERE a.user.id = :userId
              AND st.skill.id = :skillId
              AND a.status = com.evolvia.backend.assessment.entity.AttemptStatus.SUBMITTED
            ORDER BY a.submittedAt DESC, a.id DESC
            """)
    List<StudentSubtopicScore> findSubmittedSubtopicScoresForSkillOrderByLatest(
            @Param("userId") UUID userId,
            @Param("skillId") UUID skillId);
}
