package com.evolvia.backend.adaptive.repository;

import com.evolvia.backend.adaptive.entity.ResourceFeedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResourceFeedbackRepository extends JpaRepository<ResourceFeedback, UUID> {

    List<ResourceFeedback> findByUserIdAndActiveTrueOrderByUpdatedAtDesc(UUID userId);

    Optional<ResourceFeedback> findByUserIdAndCuratedResourceIdAndActiveTrue(UUID userId, UUID curatedResourceId);

    Optional<ResourceFeedback> findByUserIdAndDiscoveredResourceIdAndActiveTrue(UUID userId, UUID discoveredResourceId);
}
