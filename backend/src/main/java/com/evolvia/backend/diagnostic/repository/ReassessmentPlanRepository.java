package com.evolvia.backend.diagnostic.repository;

import com.evolvia.backend.diagnostic.entity.ReassessmentPlan;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReassessmentPlanRepository extends JpaRepository<ReassessmentPlan, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM ReassessmentPlan p WHERE p.id = :planId AND p.user.id = :userId")
    Optional<ReassessmentPlan> findByIdAndUserIdForUpdate(
            @Param("planId") UUID planId,
            @Param("userId") UUID userId);

    Optional<ReassessmentPlan> findByIdAndUserId(UUID id, UUID userId);

    List<ReassessmentPlan> findByUserIdOrderByCreatedAtDesc(UUID userId);
}
