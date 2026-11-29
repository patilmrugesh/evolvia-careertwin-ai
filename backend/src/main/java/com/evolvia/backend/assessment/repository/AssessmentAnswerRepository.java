package com.evolvia.backend.assessment.repository;

import com.evolvia.backend.assessment.entity.AssessmentAnswer;
import com.evolvia.backend.assessment.entity.AssessmentAnswerId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AssessmentAnswerRepository extends JpaRepository<AssessmentAnswer, AssessmentAnswerId> {

    @EntityGraph(attributePaths = {"question", "question.skill"})
    List<AssessmentAnswer> findByIdAttemptIdOrderByQuestionSkillIdAscQuestionIdAsc(UUID attemptId);

    List<AssessmentAnswer> findByIdAttemptIdIn(Collection<UUID> attemptIds);
}

