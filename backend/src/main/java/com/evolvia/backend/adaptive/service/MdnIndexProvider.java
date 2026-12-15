package com.evolvia.backend.adaptive.service;

import com.evolvia.backend.adaptive.entity.DiscoveredResourceType;
import com.evolvia.backend.adaptive.entity.ProviderCode;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * MDN Web Docs official search-index.json adapter.
 * Only executes for web/REST skills and caches the parsed index entries for 24h.
 */
@Component
@RequiredArgsConstructor
public class MdnIndexProvider implements ResourceDiscoveryProvider {

    private static final String MDN_INDEX_URL = "https://developer.mozilla.org/en-US/search-index.json";
    private static final Set<String> WEB_SKILLS = Set.of("html/css", "javascript", "rest");

    private final ProviderQuotaService quotaService;
    private final UrlSafetyValidator urlValidator;
    private final ObjectMapper objectMapper;

    @Value("${app.adaptive.providers.mdn.enabled:false}")
    private boolean enabled = false;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(2000))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    private volatile Instant lastFetchedAt;
    private volatile List<MdnEntry> cachedIndex = List.of();

    private record MdnEntry(String title, String url, String titleLower) {
    }

    @Override
    public ProviderCode providerCode() {
        return ProviderCode.MDN;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public List<DiscoveredCandidate> discover(DiscoveryQuery query) {
        if (!isEnabled() || query.skillName() == null
                || !WEB_SKILLS.contains(query.skillName().trim().toLowerCase(Locale.ROOT))) {
            return List.of();
        }
        if (quotaService.isCircuitOpen(ProviderCode.MDN)) {
            return List.of();
        }
        refreshIfStale();
        if (cachedIndex.isEmpty()) {
            return List.of();
        }

        String topicTerm = query.topicName() != null ? query.topicName().toLowerCase(Locale.ROOT) : "";
        String subTerm = query.subtopicName() != null ? query.subtopicName().toLowerCase(Locale.ROOT) : "";
        List<DiscoveredCandidate> out = new ArrayList<>();
        for (MdnEntry e : cachedIndex) {
            double score = 0.0;
            if (!subTerm.isBlank() && e.titleLower().contains(subTerm)) {
                score = 85.0;
            } else if (!topicTerm.isBlank() && e.titleLower().contains(topicTerm)) {
                score = 70.0;
            }
            if (score >= 50.0) {
                String rawUrl = "https://developer.mozilla.org" + e.url();
                if (urlValidator.isSafeUrl(rawUrl, false)) {
                    out.add(new DiscoveredCandidate(
                            null, null, ProviderCode.MDN, e.url(),
                            e.title(), "Official MDN Web Docs reference for " + e.title(),
                            urlValidator.validateAndCanonicalize(rawUrl, false),
                            DiscoveredResourceType.DOCUMENTATION,
                            null, null, false,
                            "MDN Web Docs (CC-BY-SA 2.5)",
                            "CC-BY-SA 2.5",
                            score
                    ));
                    if (out.size() >= 5) {
                        break;
                    }
                }
            }
        }
        return out;
    }

    private synchronized void refreshIfStale() {
        Instant now = Instant.now();
        if (lastFetchedAt != null && lastFetchedAt.plusSeconds(86400).isAfter(now) && !cachedIndex.isEmpty()) {
            return;
        }
        if (!quotaService.tryReserveQuota(ProviderCode.MDN, 1, 24)) {
            return;
        }
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(MDN_INDEX_URL))
                    .timeout(Duration.ofMillis(3000))
                    .GET()
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) {
                quotaService.recordFailure(ProviderCode.MDN);
                return;
            }
            JsonNode arr = objectMapper.readTree(resp.body());
            List<MdnEntry> parsed = new ArrayList<>();
            for (JsonNode n : arr) {
                String title = n.path("title").asText("");
                String url = n.path("url").asText("");
                if (!title.isBlank() && url.startsWith("/en-US/docs/Web/")) {
                    parsed.add(new MdnEntry(
                            title.length() <= 250 ? title : title.substring(0, 250),
                            url,
                            title.toLowerCase(Locale.ROOT)
                    ));
                }
            }
            this.cachedIndex = List.copyOf(parsed);
            this.lastFetchedAt = now;
            quotaService.recordSuccess(ProviderCode.MDN);
        } catch (Exception e) {
            quotaService.recordFailure(ProviderCode.MDN);
        }
    }
}
