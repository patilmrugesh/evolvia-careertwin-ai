package com.evolvia.backend.competency.repository;

import com.evolvia.backend.competency.entity.QuestionInvalidation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Set;
import java.util.UUID;

public interface QuestionInvalidationRepository extends JpaRepository<QuestionInvalidation, UUID> {

    @Query("SELECT qi.questionId FROM QuestionInvalidation qi")
    Set<UUID> findAllInvalidatedQuestionIds();
}
