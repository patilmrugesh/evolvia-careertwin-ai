package com.evolvia.backend.adaptive.repository;

import com.evolvia.backend.adaptive.entity.LearningSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LearningSessionRepository extends JpaRepository<LearningSession, UUID> {

    Page<LearningSession> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    List<LearningSession> findTop20ByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<LearningSession> findByIdAndUserId(UUID id, UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ls FROM LearningSession ls WHERE ls.id = :id AND ls.user.id = :userId")
    Optional<LearningSession> findByIdAndUserIdForUpdate(@Param("id") UUID id, @Param("userId") UUID userId);

    Optional<LearningSession> findByUserIdAndClientRequestId(UUID userId, String clientRequestId);

    List<LearningSession> findByUserIdAndLinkedReassessmentPlanId(UUID userId, UUID planId);
}
