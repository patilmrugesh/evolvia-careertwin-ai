package com.evolvia.backend.adaptive.repository;

import com.evolvia.backend.adaptive.entity.AdaptiveStrategyHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AdaptiveStrategyHistoryRepository extends JpaRepository<AdaptiveStrategyHistory, UUID> {

    List<AdaptiveStrategyHistory> findByUserIdOrderByCreatedAtDesc(UUID userId);

    boolean existsByUserIdAndSourceReassessmentPlanId(UUID userId, UUID planId);
}
