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
 * Optional GitHub REST Search API adapter (enabled when GITHUB_TOKEN is provided).
 */
@Component
@RequiredArgsConstructor
public class GitHubRepoProvider implements ResourceDiscoveryProvider {

    private static final int DAILY_QUOTA_UNITS = 1_000;

    private final ProviderQuotaService quotaService;
    private final UrlSafetyValidator urlValidator;
    private final ObjectMapper objectMapper;

    @Value("${app.adaptive.providers.github.token:}")
    private String token = "";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(2000))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    @Override
    public ProviderCode providerCode() {
        return ProviderCode.GITHUB;
    }

    @Override
    public boolean isEnabled() {
        return token != null && !token.isBlank();
    }

    @Override
    public List<DiscoveredCandidate> discover(DiscoveryQuery query) {
        if (!isEnabled() || !quotaService.tryReserveQuota(ProviderCode.GITHUB, 1, DAILY_QUOTA_UNITS)) {
            return List.of();
        }
        String term = (query.skillName() != null ? query.skillName() : "")
                + (query.topicName() != null ? " " + query.topicName() : "") + " examples";
        String url = "https://api.github.com/search/repositories?sort=stars&order=desc&per_page=3&q="
                + URLEncoder.encode(term.trim(), StandardCharsets.UTF_8);
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                    .header("Accept", "application/vnd.github+json")
                    .header("Authorization", "Bearer " + token)
                    .timeout(Duration.ofMillis(3000))
                    .GET()
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 429 || resp.statusCode() == 403) {
                quotaService.applyProviderBackoff(ProviderCode.GITHUB, 900, DAILY_QUOTA_UNITS);
                return List.of();
            }
            if (resp.statusCode() != 200 || resp.body().length() > 512_000) {
                quotaService.recordFailure(ProviderCode.GITHUB);
                return List.of();
            }
            quotaService.recordSuccess(ProviderCode.GITHUB);
            List<DiscoveredCandidate> out = new ArrayList<>();
            for (JsonNode repo : objectMapper.readTree(resp.body()).path("items")) {
                String htmlUrl = repo.path("html_url").asText("");
                if (!urlValidator.isSafeUrl(htmlUrl, false)) {
                    continue;
                }
                String canonical = urlValidator.validateAndCanonicalize(htmlUrl, false);
                String fullName = repo.path("full_name").asText("GitHub Repo");
                String license = repo.path("license").path("spdx_id").asText("See repository");
                out.add(new DiscoveredCandidate(
                        null, null, ProviderCode.GITHUB, repo.path("id").asText(""),
                        fullName, repo.path("description").asText("Open-source reference project"),
                        canonical, DiscoveredResourceType.PROJECT_REPO,
                        null, null, false,
                        "GitHub · " + fullName,
                        license,
                        55.0
                ));
            }
            return out;
        } catch (Exception e) {
            quotaService.recordFailure(ProviderCode.GITHUB);
            return List.of();
        }
    }
}
