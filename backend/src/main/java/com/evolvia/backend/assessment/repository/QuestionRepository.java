package com.evolvia.backend.assessment.repository;

import com.evolvia.backend.assessment.entity.Question;
import com.evolvia.backend.assessment.entity.QuestionReviewStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface QuestionRepository extends JpaRepository<Question, UUID> {

    interface TaxonomyQuestionCount {
        UUID getSkillId();
        UUID getTopicId();
        UUID getSubtopicId();
        long getQuestionCount();
    }

    interface QuestionGroupExposure {
        UUID getQuestionGroupId();
        Instant getLastExposedAt();
    }

    interface QuestionGroupEncounterCount {
        UUID getQuestionGroupId();
        long getEncounterCount();
    }

    @EntityGraph(attributePaths = {"skill", "topic", "subtopic"})
    List<Question> findByActiveTrueAndReviewStatusOrderBySkillIdAscIdAsc(QuestionReviewStatus reviewStatus);

    @EntityGraph(attributePaths = {"skill", "topic", "subtopic"})
    List<Question> findByActiveTrueAndReviewStatusAndSkillIdInOrderBySkillIdAscIdAsc(
            QuestionReviewStatus reviewStatus, Collection<UUID> skillIds);

    @EntityGraph(attributePaths = {"skill", "topic", "subtopic"})
    List<Question> findByActiveTrueAndReviewStatusAndTopicIdOrderByIdAsc(
            QuestionReviewStatus reviewStatus, UUID topicId);

    @EntityGraph(attributePaths = {"skill", "topic", "subtopic"})
    List<Question> findByActiveTrueAndReviewStatusAndSubtopicIdOrderByIdAsc(
            QuestionReviewStatus reviewStatus, UUID subtopicId);

    @Query("""
            SELECT COUNT(DISTINCT q.difficulty) FROM Question q
            WHERE q.skill.id = :skillId
              AND q.active = true
              AND q.reviewStatus = com.evolvia.backend.assessment.entity.QuestionReviewStatus.PUBLISHED
            """)
    int countDistinctPublishedDifficultiesBySkillId(@Param("skillId") UUID skillId);

    @Query("""
            SELECT q.questionGroupId AS questionGroupId,
                   MAX(att.startedAt) AS lastExposedAt
            FROM AssessmentAnswer ans
            JOIN ans.question q
            JOIN ans.attempt att
            WHERE att.user.id = :userId
            GROUP BY q.questionGroupId
            """)
    List<QuestionGroupExposure> findQuestionGroupExposureByUserId(@Param("userId") UUID userId);

    @Query("""
            SELECT q.questionGroupId AS questionGroupId,
                   COUNT(ans) AS encounterCount
            FROM AssessmentAnswer ans
            JOIN ans.question q
            JOIN ans.attempt att
            WHERE att.user.id = :userId
              AND att.status IN (
                  com.evolvia.backend.assessment.entity.AttemptStatus.STARTED,
                  com.evolvia.backend.assessment.entity.AttemptStatus.SUBMITTED
              )
            GROUP BY q.questionGroupId
            """)
    List<QuestionGroupEncounterCount> findGroupEncounterCountsForUser(@Param("userId") UUID userId);

    @EntityGraph(attributePaths = {"skill"})
    List<Question> findByActiveTrueOrderBySkillIdAscIdAsc();

    @EntityGraph(attributePaths = {"skill"})
    List<Question> findByActiveTrueAndSkillIdInOrderBySkillIdAscIdAsc(Collection<UUID> skillIds);

    @Query("""
            SELECT q.skill.id AS skillId,
                   q.topic.id AS topicId,
                   q.subtopic.id AS subtopicId,
                   COUNT(q.id) AS questionCount
            FROM Question q
            WHERE q.active = true
              AND q.reviewStatus = com.evolvia.backend.assessment.entity.QuestionReviewStatus.PUBLISHED
            GROUP BY q.skill.id, q.topic.id, q.subtopic.id
            """)
    List<TaxonomyQuestionCount> countActiveGroupedByTaxonomy();

    long countByActiveTrueAndSkillIdIn(Collection<UUID> skillIds);

    long countByActiveTrue();
}

