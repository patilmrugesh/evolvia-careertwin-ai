package com.evolvia.backend.adaptive.service;

import com.evolvia.backend.adaptive.entity.DiscoveredResourceType;
import com.evolvia.backend.adaptive.entity.ProviderCode;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Optional YouTube Data API v3 adapter (disabled when YOUTUBE_API_KEY is unset).
 * Quota: 10,000 units/day default; search.list = 100 units/call.
 */
@Component
@RequiredArgsConstructor
public class YouTubeDiscoveryProvider implements ResourceDiscoveryProvider {

    private static final int DAILY_QUOTA_UNITS = 10_000;
    private static final int SEARCH_COST_UNITS = 100;

    private final ProviderQuotaService quotaService;
    private final UrlSafetyValidator urlValidator;
    private final ObjectMapper objectMapper;

    @Value("${app.adaptive.providers.youtube.api-key:}")
    private String apiKey = "";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(2000))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    @Override
    public ProviderCode providerCode() {
        return ProviderCode.YOUTUBE;
    }

    @Override
    public boolean isEnabled() {
        return apiKey != null && !apiKey.isBlank();
    }

    @Override
    public List<DiscoveredCandidate> discover(DiscoveryQuery query) {
        if (!isEnabled() || !quotaService.tryReserveQuota(ProviderCode.YOUTUBE, SEARCH_COST_UNITS, DAILY_QUOTA_UNITS)) {
            return List.of();
        }
        String term = buildQueryTerm(query);
        String url = "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&maxResults=5&safeSearch=strict&q="
                + URLEncoder.encode(term, StandardCharsets.UTF_8)
                + "&key=" + URLEncoder.encode(apiKey, StandardCharsets.UTF_8);
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofMillis(3000))
                    .GET()
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 429 || resp.statusCode() == 403) {
                quotaService.applyProviderBackoff(ProviderCode.YOUTUBE, 3600, DAILY_QUOTA_UNITS);
                return List.of();
            }
            if (resp.statusCode() != 200 || resp.body().length() > 512_000) {
                quotaService.recordFailure(ProviderCode.YOUTUBE);
                return List.of();
            }
            quotaService.recordSuccess(ProviderCode.YOUTUBE);
            JsonNode items = objectMapper.readTree(resp.body()).path("items");
            List<DiscoveredCandidate> out = new ArrayList<>();
            for (JsonNode item : items) {
                String videoId = item.path("id").path("videoId").asText("");
                if (videoId.isBlank()) {
                    continue;
                }
                String rawUrl = "https://www.youtube.com/watch?v=" + videoId;
                if (!urlValidator.isSafeUrl(rawUrl, false)) {
                    continue;
                }
                String canonical = urlValidator.validateAndCanonicalize(rawUrl, false);
                String title = truncate(item.path("snippet").path("title").asText("YouTube Tutorial"), 280);
                String channel = item.path("snippet").path("channelTitle").asText("YouTube");
                out.add(new DiscoveredCandidate(
                        null, null, ProviderCode.YOUTUBE, videoId,
                        title, truncate(item.path("snippet").path("description").asText(""), 400),
                        canonical, DiscoveredResourceType.VIDEO,
                        null, null, false,
                        "YouTube · " + truncate(channel, 80),
                        "YouTube Terms of Service",
                        65.0
                ));
            }
            return out;
        } catch (Exception e) {
            quotaService.recordFailure(ProviderCode.YOUTUBE);
            return List.of();
        }
    }

    private String buildQueryTerm(DiscoveryQuery q) {
        StringBuilder sb = new StringBuilder();
        if (q.skillName() != null) sb.append(q.skillName()).append(' ');
        if (q.topicName() != null) sb.append(q.topicName()).append(' ');
        if (q.subtopicName() != null) sb.append(q.subtopicName()).append(' ');
        sb.append("tutorial");
        return sb.toString().trim();
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max);
    }
}
