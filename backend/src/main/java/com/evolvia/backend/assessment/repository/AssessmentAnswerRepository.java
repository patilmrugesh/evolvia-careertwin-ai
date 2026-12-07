package com.evolvia.backend.assessment.repository;

import com.evolvia.backend.assessment.entity.AssessmentAnswer;
import com.evolvia.backend.assessment.entity.AssessmentAnswerId;
import org.springframework.data.domain.Pageable;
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
              AND a.status IN (
                  com.evolvia.backend.assessment.entity.AttemptStatus.STARTED,
                  com.evolvia.backend.assessment.entity.AttemptStatus.SUBMITTED
              )
              AND NOT EXISTS (
                  SELECT 1 FROM com.evolvia.backend.competency.entity.QuestionInvalidation qi
                  WHERE qi.questionId = q.id
              )
            ORDER BY a.startedAt ASC, a.id ASC, q.id ASC
            """)
    List<AssessmentAnswer> findAssignedAnswersChronological(
            @Param("userId") UUID userId,
            Pageable pageable);
}

