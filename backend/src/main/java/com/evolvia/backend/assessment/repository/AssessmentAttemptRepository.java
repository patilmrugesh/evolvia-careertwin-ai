package com.evolvia.backend.assessment.repository;

import com.evolvia.backend.assessment.entity.AssessmentAttempt;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AssessmentAttemptRepository extends JpaRepository<AssessmentAttempt, UUID> {

    @EntityGraph(attributePaths = {"role"})
    Optional<AssessmentAttempt> findByIdAndUserId(UUID id, UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AssessmentAttempt a LEFT JOIN FETCH a.role WHERE a.id = :id AND a.user.id = :userId")
    Optional<AssessmentAttempt> findByIdAndUserIdForUpdate(@Param("id") UUID id, @Param("userId") UUID userId);

    @EntityGraph(attributePaths = {"role"})
    List<AssessmentAttempt> findByUserIdOrderByStartedAtDesc(UUID userId);
}

