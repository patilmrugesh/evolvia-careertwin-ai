package com.evolvia.backend.adaptive.service;

import com.evolvia.backend.adaptive.entity.DiscoveredResourceType;
import com.evolvia.backend.adaptive.entity.ProviderCode;
import com.evolvia.backend.roadmap.entity.ResourceDifficulty;

import java.util.List;
import java.util.UUID;

/**
 * Pluggable SPI for curated and external educational resource providers.
 */
public interface ResourceDiscoveryProvider {

    record DiscoveryQuery(
            UUID skillId,
            String skillName,
            UUID topicId,
            String topicName,
            UUID subtopicId,
            String subtopicName,
            String learningObjective
    ) {
    }

    record DiscoveredCandidate(
            UUID curatedResourceId,
            UUID discoveredResourceId,
            ProviderCode providerCode,
            String externalId,
            String title,
            String summary,
            String canonicalUrl,
            DiscoveredResourceType resourceType,
            ResourceDifficulty difficulty,
            Integer estimatedMinutes,
            boolean metadataVerified,
            String attributionText,
            String licenseName,
            double conceptMatchScore
    ) {
    }

    ProviderCode providerCode();

    boolean isEnabled();

    List<DiscoveredCandidate> discover(DiscoveryQuery query);
}
