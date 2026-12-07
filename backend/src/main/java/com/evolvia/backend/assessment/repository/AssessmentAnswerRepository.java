package com.evolvia.backend.assessment.repository;

import com.evolvia.backend.assessment.entity.AssessmentAnswer;
import com.evolvia.backend.assessment.entity.AssessmentAnswerId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AssessmentAnswerRepository extends JpaRepository<AssessmentAnswer, AssessmentAnswerId> {

    @EntityGraph(attributePaths = {"question", "question.skill"})
    List<AssessmentAnswer> findByIdAttemptIdOrderByQuestionSkillIdAscQuestionIdAsc(UUID attemptId);

    List<AssessmentAnswer> findByIdAttemptIdIn(Collection<UUID> attemptIds);

    @Query("""
            SELECT ans FROM AssessmentAnswer ans
            JOIN FETCH ans.attempt a
            JOIN FETCH ans.question q
            JOIN FETCH q.skill
            LEFT JOIN FETCH q.topic
            LEFT JOIN FETCH q.subtopic
            WHERE a.user.id = :userId
              AND a.status = com.evolvia.backend.assessment.entity.AttemptStatus.SUBMITTED
            ORDER BY a.submittedAt ASC, a.id ASC, q.id ASC
            """)
    List<AssessmentAnswer> findSubmittedAnswersChronological(@Param("userId") UUID userId);
}

