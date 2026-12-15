package com.evolvia.backend.assessment.repository;

import com.evolvia.backend.assessment.entity.AssessmentAnswer;
import com.evolvia.backend.assessment.entity.AssessmentAnswerId;
import com.evolvia.backend.assessment.entity.AttemptStatus;
import com.evolvia.backend.assessment.entity.Difficulty;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AssessmentAnswerRepository extends JpaRepository<AssessmentAnswer, AssessmentAnswerId> {

    record AssignedObservationRow(
            UUID attemptId,
            AttemptStatus attemptStatus,
            Instant startedAt,
            Instant submittedAt,
            UUID questionId,
            UUID questionGroupId,
            Difficulty difficulty,
            UUID skillId,
            UUID topicId,
            UUID subtopicId,
            Boolean isCorrect
    ) {}

    @EntityGraph(attributePaths = {"question", "question.skill"})
    List<AssessmentAnswer> findByIdAttemptIdOrderByQuestionSkillIdAscQuestionIdAsc(UUID attemptId);

    List<AssessmentAnswer> findByIdAttemptIdIn(Collection<UUID> attemptIds);

    @Query("""
            SELECT new com.evolvia.backend.assessment.repository.AssessmentAnswerRepository$AssignedObservationRow(
                a.id,
                a.status,
                a.startedAt,
                a.submittedAt,
                q.id,
                q.questionGroupId,
                q.difficulty,
                q.skill.id,
                t.id,
                st.id,
                ans.isCorrect
            )
            FROM AssessmentAnswer ans
            JOIN ans.attempt a
            JOIN ans.question q
            LEFT JOIN q.topic t
            LEFT JOIN q.subtopic st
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
    List<AssignedObservationRow> findAssignedObservationRowsChronological(
            @Param("userId") UUID userId,
            Pageable pageable);

    @EntityGraph(attributePaths = {"question", "question.skill", "question.topic", "question.subtopic", "attempt"})
    @Query("""
            SELECT ans FROM AssessmentAnswer ans
            JOIN ans.attempt a
            JOIN ans.question q
            WHERE a.user.id = :userId
              AND a.status = com.evolvia.backend.assessment.entity.AttemptStatus.SUBMITTED
              AND a.submittedAt >= :since
              AND ans.isCorrect = false
              AND NOT EXISTS (
                  SELECT 1 FROM com.evolvia.backend.competency.entity.QuestionInvalidation qi
                  WHERE qi.questionId = q.id
              )
            ORDER BY a.submittedAt DESC, a.id DESC, q.id DESC
            """)
    List<AssessmentAnswer> findRecentIncorrectAnswersForUser(
            @Param("userId") UUID userId,
            @Param("since") Instant since,
            Pageable pageable);
}

