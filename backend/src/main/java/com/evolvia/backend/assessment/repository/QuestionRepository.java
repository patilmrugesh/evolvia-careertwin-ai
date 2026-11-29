package com.evolvia.backend.assessment.repository;

import com.evolvia.backend.assessment.entity.Question;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface QuestionRepository extends JpaRepository<Question, UUID> {

    @EntityGraph(attributePaths = {"skill"})
    List<Question> findByActiveTrueOrderBySkillIdAscIdAsc();

    @EntityGraph(attributePaths = {"skill"})
    List<Question> findByActiveTrueAndSkillIdInOrderBySkillIdAscIdAsc(Collection<UUID> skillIds);

    long countByActiveTrueAndSkillIdIn(Collection<UUID> skillIds);

    long countByActiveTrue();
}

