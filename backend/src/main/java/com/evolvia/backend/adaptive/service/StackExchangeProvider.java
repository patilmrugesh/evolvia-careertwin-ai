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
 * Stack Exchange API v2.3 adapter — strictly disabled unless STACKEXCHANGE_KEY is provided.
 */
@Component
@RequiredArgsConstructor
public class StackExchangeProvider implements ResourceDiscoveryProvider {

    private static final int DAILY_QUOTA_UNITS = 10_000;

    private final ProviderQuotaService quotaService;
    private final UrlSafetyValidator urlValidator;
    private final ObjectMapper objectMapper;

    @Value("${app.adaptive.providers.stackexchange.api-key:}")
    private String apiKey = "";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(2000))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    @Override
    public ProviderCode providerCode() {
        return ProviderCode.STACKEXCHANGE;
    }

    @Override
    public boolean isEnabled() {
        return apiKey != null && !apiKey.isBlank();
    }

    @Override
    public List<DiscoveredCandidate> discover(DiscoveryQuery query) {
        if (!isEnabled() || !quotaService.tryReserveQuota(ProviderCode.STACKEXCHANGE, 1, DAILY_QUOTA_UNITS)) {
            return List.of();
        }
        String term = (query.topicName() != null ? query.topicName() : query.skillName())
                + (query.subtopicName() != null ? " " + query.subtopicName() : "");
        String url = "https://api.stackexchange.com/2.3/search/advanced?order=desc&sort=votes&accepted=True&site=stackoverflow&pagesize=5&q="
                + URLEncoder.encode(term.trim(), StandardCharsets.UTF_8)
                + "&key=" + URLEncoder.encode(apiKey, StandardCharsets.UTF_8);
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofMillis(3000))
                    .GET()
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 429 || resp.statusCode() == 400) {
                quotaService.applyProviderBackoff(ProviderCode.STACKEXCHANGE, 600, DAILY_QUOTA_UNITS);
                return List.of();
            }
            if (resp.statusCode() != 200 || resp.body().length() > 512_000) {
                quotaService.recordFailure(ProviderCode.STACKEXCHANGE);
                return List.of();
            }
            JsonNode root = objectMapper.readTree(resp.body());
            if (root.has("backoff")) {
                quotaService.applyProviderBackoff(ProviderCode.STACKEXCHANGE, root.get("backoff").asLong(60), DAILY_QUOTA_UNITS);
            } else {
                quotaService.recordSuccess(ProviderCode.STACKEXCHANGE);
            }
            List<DiscoveredCandidate> out = new ArrayList<>();
            for (JsonNode item : root.path("items")) {
                String link = item.path("link").asText("");
                if (!urlValidator.isSafeUrl(link, false)) {
                    continue;
                }
                String canonical = urlValidator.validateAndCanonicalize(link, false);
                String title = item.path("title").asText("Stack Overflow Discussion");
                String qid = item.path("question_id").asText("");
                out.add(new DiscoveredCandidate(
                        null, null, ProviderCode.STACKEXCHANGE, qid,
                        title.length() <= 280 ? title : title.substring(0, 280),
                        "Community Q&A explanation for " + term.trim(),
                        canonical, DiscoveredResourceType.Q_AND_A,
                        null, null, false,
                        "Stack Overflow (CC BY-SA 4.0)",
                        "CC BY-SA 4.0",
                        60.0
                ));
            }
            return out;
        } catch (Exception e) {
            quotaService.recordFailure(ProviderCode.STACKEXCHANGE);
            return List.of();
        }
    }
}
