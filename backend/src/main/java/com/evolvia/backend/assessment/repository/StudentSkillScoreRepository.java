package com.evolvia.backend.assessment.repository;

import com.evolvia.backend.assessment.entity.StudentSkillScore;
import com.evolvia.backend.assessment.entity.StudentSkillScoreId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface StudentSkillScoreRepository extends JpaRepository<StudentSkillScore, StudentSkillScoreId> {

    @EntityGraph(attributePaths = {"skill"})
    List<StudentSkillScore> findByIdAttemptIdOrderBySkillNameAsc(UUID attemptId);

    @EntityGraph(attributePaths = {"skill"})
    List<StudentSkillScore> findByIdAttemptIdInOrderBySkillNameAsc(Collection<UUID> attemptIds);
}

