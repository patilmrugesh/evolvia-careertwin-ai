package com.evolvia.backend.adaptive.service;

import com.evolvia.backend.adaptive.entity.DiscoveredResourceType;
import com.evolvia.backend.adaptive.entity.ProviderCode;
import com.evolvia.backend.roadmap.entity.LearningResource;
import com.evolvia.backend.roadmap.entity.ResourceType;
import com.evolvia.backend.roadmap.repository.LearningResourceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class CuratedCatalogueProvider implements ResourceDiscoveryProvider {

    private final LearningResourceRepository resourceRepository;

    @Override
    public ProviderCode providerCode() {
        return ProviderCode.CURATED;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public List<DiscoveredCandidate> discover(DiscoveryQuery query) {
        if (query.skillId() == null) {
            return List.of();
        }
        List<LearningResource> resources = resourceRepository.findActiveWithTaxonomyBySkillIds(List.of(query.skillId()));
        List<DiscoveredCandidate> out = new ArrayList<>(resources.size());
        for (LearningResource r : resources) {
            double matchScore = 70.0;
            if (query.subtopicId() != null && r.getSubtopic() != null && r.getSubtopic().getId().equals(query.subtopicId())) {
                matchScore = 100.0;
            } else if (query.topicId() != null && r.getTopic() != null && r.getTopic().getId().equals(query.topicId())) {
                matchScore = 85.0;
            }
            out.add(new DiscoveredCandidate(
                    r.getId(),
                    null,
                    ProviderCode.CURATED,
                    r.getId().toString(),
                    r.getTitle(),
                    r.getLearningObjective(),
                    r.getUrl(),
                    mapType(r.getResourceType()),
                    r.getDifficulty(),
                    r.getEstimatedMinutes(),
                    true,
                    "Curated by Evolvia (" + r.getProvider() + ")",
                    null,
                    matchScore
            ));
        }
        return out;
    }

    private DiscoveredResourceType mapType(ResourceType rt) {
        if (rt == null) {
            return DiscoveredResourceType.DOCUMENTATION;
        }
        return switch (rt) {
            case VIDEO -> DiscoveredResourceType.VIDEO;
            case INTERACTIVE -> DiscoveredResourceType.INTERACTIVE;
            case EXERCISE -> DiscoveredResourceType.EXERCISE;
            case TUTORIAL -> DiscoveredResourceType.TUTORIAL;
            case DOCUMENTATION -> DiscoveredResourceType.DOCUMENTATION;
            default -> DiscoveredResourceType.DOCUMENTATION;
        };
    }
}
