package com.evolvia.backend.config;

import com.evolvia.backend.auth.service.AuthenticatedUser;
import com.evolvia.backend.common.dto.ApiErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Fixed-window per-client rate limiting filter for sensitive endpoints.
 *
 * <p>Uses {@code request.getRemoteAddr()} for unauthenticated endpoints (never
 * trusting unverified {@code X-Forwarded-For} headers) and authenticated
 * {@code userId} when available.
 *
 * <p>Limitation: In-memory per-instance state; multi-instance horizontal scaling
 * would require a shared Redis/bucket store in a future release.
 */
@Slf4j
@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60_000L;
    private static final int MAX_BUCKETS = 10_000;

    private final ObjectMapper objectMapper;
    private final boolean enabled;
    private final int authLimitPerMinute;
    private final int actionLimitPerMinute;

    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();
    private final AtomicInteger requestTick = new AtomicInteger(0);

    public RateLimitingFilter(
            ObjectMapper objectMapper,
            @Value("${app.rate-limit.enabled:true}") boolean enabled,
            @Value("${app.rate-limit.auth-per-minute:20}") int authLimitPerMinute,
            @Value("${app.rate-limit.action-per-minute:30}") int actionLimitPerMinute) {
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.authLimitPerMinute = authLimitPerMinute;
        this.actionLimitPerMinute = actionLimitPerMinute;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (!enabled || !HttpMethod.POST.matches(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        Rule rule = matchRule(path);
        if (rule == null) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientKey = resolveClientKey(request, rule.scope());
        String bucketKey = rule.bucket() + ":" + clientKey;
        long now = System.currentTimeMillis();

        if (requestTick.incrementAndGet() % 100 == 0 || counters.size() >= MAX_BUCKETS) {
            counters.entrySet().removeIf(entry -> now - entry.getValue().windowStartMs >= WINDOW_MS);
            if (counters.size() >= MAX_BUCKETS) {
                counters.clear();
            }
        }

        WindowCounter counter = counters.compute(bucketKey, (k, existing) -> {
            if (existing == null || now - existing.windowStartMs >= WINDOW_MS) {
                return new WindowCounter(now, new AtomicInteger(1));
            }
            existing.count.incrementAndGet();
            return existing;
        });

        if (counter.count.get() > rule.limit()) {
            long retryAfterSeconds = Math.max(1L, (WINDOW_MS - (now - counter.windowStartMs)) / 1000L);
            log.warn("Security event: rate limit exceeded for bucket={} client={}", rule.bucket(), clientKey);

            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");

            ApiErrorResponse body = ApiErrorResponse.builder()
                    .status(HttpStatus.TOO_MANY_REQUESTS.value())
                    .code("RATE_LIMIT_EXCEEDED")
                    .message("Too many requests. Please try again in " + retryAfterSeconds + " seconds.")
                    .build();
            objectMapper.writeValue(response.getWriter(), body);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private Rule matchRule(String path) {
        if ("/api/v1/auth/register".equals(path)) {
            return new Rule("auth-register", authLimitPerMinute, "ip");
        }
        if ("/api/v1/auth/login".equals(path)) {
            return new Rule("auth-login", authLimitPerMinute, "ip");
        }
        if ("/api/v1/auth/refresh".equals(path)) {
            return new Rule("auth-refresh", Math.max(authLimitPerMinute, 30), "ip");
        }
        if ("/api/v1/assessments/start".equals(path) || "/api/v1/assessments/submit".equals(path)) {
            return new Rule("assessment-write", actionLimitPerMinute, "user-or-ip");
        }
        if ("/api/v1/roadmaps".equals(path) || (path.startsWith("/api/v1/roadmaps/") && path.endsWith("/regenerate"))) {
            return new Rule("roadmap-write", actionLimitPerMinute, "user-or-ip");
        }
        return null;
    }

    private String resolveClientKey(HttpServletRequest request, String scope) {
        if ("user-or-ip".equals(scope)) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
                return user.userId().toString();
            }
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
    }

    public void resetForTests() {
        counters.clear();
    }

    private record Rule(String bucket, int limit, String scope) {}

    private record WindowCounter(long windowStartMs, AtomicInteger count) {}
}

