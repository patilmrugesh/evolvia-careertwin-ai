package com.evolvia.backend.adaptive;

import com.evolvia.backend.adaptive.entity.DiscoveredResource;
import com.evolvia.backend.adaptive.entity.DiscoveredResourceConcept;
import com.evolvia.backend.adaptive.entity.DiscoveredResourceType;
import com.evolvia.backend.adaptive.entity.ProviderCode;
import com.evolvia.backend.adaptive.repository.DiscoveredResourceConceptRepository;
import com.evolvia.backend.adaptive.repository.DiscoveredResourceRepository;
import com.evolvia.backend.adaptive.repository.ProviderQuotaUsageRepository;
import com.evolvia.backend.adaptive.service.ProviderQuotaService;
import com.evolvia.backend.adaptive.service.ResourceDiscoveryProvider;
import com.evolvia.backend.adaptive.service.ResourceRankingService;
import com.evolvia.backend.adaptive.service.UrlSafetyValidator;
import com.evolvia.backend.adaptive.entity.LearningStrategy;
import com.evolvia.backend.competency.entity.ConceptGranularity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class AdaptiveExternalDiscoveryTest {

    @Autowired private ProviderQuotaService quotaService;
    @Autowired private ProviderQuotaUsageRepository quotaRepository;
    @Autowired private DiscoveredResourceRepository discoveredResourceRepository;
    @Autowired private DiscoveredResourceConceptRepository discoveredConceptRepository;
    @Autowired private UrlSafetyValidator urlValidator;
    @Autowired private ResourceRankingService rankingService;

    @Test
    void circuitBreaker_opensAfterThreeFailures_andRespectsBackoff() {
        quotaRepository.deleteAll();
        quotaService.recordSuccess(ProviderCode.MDN);
        assertThat(quotaService.isCircuitOpen(ProviderCode.MDN)).isFalse();

        quotaService.recordFailure(ProviderCode.MDN);
        quotaService.recordFailure(ProviderCode.MDN);
        assertThat(quotaService.isCircuitOpen(ProviderCode.MDN)).isFalse();

        quotaService.recordFailure(ProviderCode.MDN);
        assertThat(quotaService.isCircuitOpen(ProviderCode.MDN)).isTrue();
        assertThat(quotaService.tryReserveQuota(ProviderCode.MDN, 1, 24)).isFalse();

        quotaService.recordSuccess(ProviderCode.MDN);
        assertThat(quotaService.isCircuitOpen(ProviderCode.MDN)).isFalse();

        // Provider backoff blocks reservation until backoff window expires
        quotaService.applyProviderBackoff(ProviderCode.GITHUB, 120, 1000);
        assertThat(quotaService.tryReserveQuota(ProviderCode.GITHUB, 1, 1000)).isFalse();
    }

    @Test
    void cacheExpiration_excludesExpiredDiscoveredResources() {
        discoveredConceptRepository.deleteAll();
        discoveredResourceRepository.deleteAll();

        String canonical = urlValidator.validateAndCanonicalize("https://developer.mozilla.org/en-US/docs/Web/HTTP/Overview", false);
        DiscoveredResource expired = discoveredResourceRepository.save(DiscoveredResource.builder()
                .canonicalUrlHash(urlValidator.sha256(canonical))
                .canonicalUrl(canonical)
                .providerCode(ProviderCode.MDN)
                .externalId("/en-US/docs/Web/HTTP/Overview")
                .title("Expired MDN HTTP")
                .summary("Expired cache entry")
                .resourceType(DiscoveredResourceType.DOCUMENTATION)
                .metadataVerified(false)
                .attributionText("MDN Web Docs")
                .active(true)
                .fetchedAt(Instant.now().minusSeconds(172800))
                .expiresAt(Instant.now().minusSeconds(3600))
                .build());

        List<DiscoveredResource> active = discoveredResourceRepository
                .findByProviderCodeAndActiveTrueAndExpiresAtAfter(ProviderCode.MDN, Instant.now());
        assertThat(active).noneMatch(r -> r.getId().equals(expired.getId()));
    }

    @Test
    void ssrfAndUnsafeUrls_areRejectedWhileApprovedCanonicalUrlsDeduplicate() {
        assertThat(urlValidator.isSafeUrl("https://10.0.0.5/secret", false)).isFalse();
        assertThat(urlValidator.isSafeUrl("https://172.16.0.1/secret", false)).isFalse();
        assertThat(urlValidator.isSafeUrl("https://192.168.1.1/secret", false)).isFalse();
        assertThat(urlValidator.isSafeUrl("https://[::1]/secret", false)).isFalse();
        assertThat(urlValidator.isSafeUrl("javascript:alert(1)", false)).isFalse();

        UUID cId = UUID.randomUUID();
        var ranked = rankingService.rankCandidates(
                List.of(
                        new ResourceDiscoveryProvider.DiscoveredCandidate(
                                cId, null, ProviderCode.CURATED, "cur-1",
                                "Spring Boot Reference", "Official docs",
                                "https://docs.spring.io/spring-boot/index.html?utm_source=test",
                                DiscoveredResourceType.DOCUMENTATION, null, 20, true,
                                "Curated", null, 85.0
                        ),
                        new ResourceDiscoveryProvider.DiscoveredCandidate(
                                null, null, ProviderCode.GITHUB, "gh-1",
                                "Duplicate Spring Docs", "Dup",
                                "https://docs.spring.io/spring-boot/index.html",
                                DiscoveredResourceType.DOCUMENTATION, null, null, false,
                                "GitHub", "Apache-2.0", 90.0
                        ),
                        new ResourceDiscoveryProvider.DiscoveredCandidate(
                                null, null, ProviderCode.YOUTUBE, "yt-low",
                                "Low Relevance Video", "Too generic",
                                "https://www.youtube.com/watch?v=lowrel",
                                DiscoveredResourceType.VIDEO, null, null, false,
                                "YouTube", "ToS", 30.0 // Below MIN_EXTERNAL_RELEVANCE (50)
                        )
                ),
                new ResourceRankingService.RankingContext(
                        LearningStrategy.FOUNDATIONAL_CONCEPT, BigDecimal.valueOf(50),
                        null, 30, Set.of(), Map.of(), Set.of()
                )
        );
        assertThat(ranked).hasSize(1);
        assertThat(ranked.get(0).providerCode()).isEqualTo(ProviderCode.CURATED);
    }
}
