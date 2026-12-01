package com.evolvia.backend.config;

import com.evolvia.backend.auth.service.AuthenticatedUser;
import com.evolvia.backend.common.dto.ApiErrorResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.LongSupplier;

/**
 * Fixed-window rate limiting filter for sensitive authentication and write endpoints.
 *
 * <p>Layered defense for {@code POST /api/v1/auth/login} and {@code /api/v1/auth/register}:
 * <ol>
 *   <li>Per-IP bucket using {@code request.getRemoteAddr()} (never trusting arbitrary
 *       client-supplied {@code X-Forwarded-For} headers).</li>
 *   <li>Per-account bucket keyed by SHA-256 of the normalized email address, preventing
 *       credential-stuffing bypass via rotating IPs or forged forwarding headers while
 *       auto-expiring in 60 seconds so legitimate students cannot be permanently locked out.</li>
 *   <li>Bounded global auth burst bucket protecting the 512 MB instance and database
 *       from distributed attacks across rotating IPs and accounts.</li>
 * </ol>
 *
 * <p>Storage is bounded to {@value #MAX_BUCKETS} entries with periodic expired-bucket eviction.
 * Single-instance in-memory state is a documented MVP limitation.
 */
@Slf4j
@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60_000L;
    private static final int MAX_BUCKETS = 10_000;
    private static final int MAX_AUTH_BODY_BYTES = 16 * 1024;

    private final ObjectMapper objectMapper;
    private final boolean enabled;
    private final int authLimitPerMinute;
    private final int authAccountLimitPerMinute;
    private final int authGlobalLimitPerMinute;
    private final int actionLimitPerMinute;
    private final LongSupplier clockMillis;

    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();
    private final AtomicInteger requestTick = new AtomicInteger(0);

    @Autowired
    public RateLimitingFilter(
            ObjectMapper objectMapper,
            @Value("${app.rate-limit.enabled:true}") boolean enabled,
            @Value("${app.rate-limit.auth-per-minute:20}") int authLimitPerMinute,
            @Value("${app.rate-limit.auth-account-per-minute:10}") int authAccountLimitPerMinute,
            @Value("${app.rate-limit.auth-global-per-minute:120}") int authGlobalLimitPerMinute,
            @Value("${app.rate-limit.action-per-minute:30}") int actionLimitPerMinute) {
        this(
                objectMapper,
                enabled,
                authLimitPerMinute,
                authAccountLimitPerMinute,
                authGlobalLimitPerMinute,
                actionLimitPerMinute,
                System::currentTimeMillis
        );
    }

    public RateLimitingFilter(
            ObjectMapper objectMapper,
            boolean enabled,
            int authLimitPerMinute,
            int authAccountLimitPerMinute,
            int authGlobalLimitPerMinute,
            int actionLimitPerMinute,
            LongSupplier clockMillis) {
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.authLimitPerMinute = authLimitPerMinute;
        this.authAccountLimitPerMinute = authAccountLimitPerMinute;
        this.authGlobalLimitPerMinute = authGlobalLimitPerMinute;
        this.actionLimitPerMinute = actionLimitPerMinute;
        this.clockMillis = clockMillis;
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
        if (!isRateLimitedPath(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        HttpServletRequest effectiveRequest = request;
        List<BucketRule> rules = new ArrayList<>(3);

        if ("/api/v1/auth/register".equals(path) || "/api/v1/auth/login".equals(path)) {
            String bucketPrefix = "/api/v1/auth/register".equals(path) ? "auth-register" : "auth-login";
            String remoteIp = resolveRemoteIp(request);
            rules.add(new BucketRule(bucketPrefix + "-ip:" + remoteIp, authLimitPerMinute));

            if (isJsonRequest(request) && request.getContentLengthLong() <= MAX_AUTH_BODY_BYTES) {
                CachedBodyHttpServletRequest cached = new CachedBodyHttpServletRequest(request, MAX_AUTH_BODY_BYTES);
                effectiveRequest = cached;
                String accountHash = extractNormalizedEmailHash(cached.getCachedBody());
                if (accountHash != null) {
                    rules.add(new BucketRule(bucketPrefix + "-acct:" + accountHash, authAccountLimitPerMinute));
                }
            }

            rules.add(new BucketRule("auth-global", authGlobalLimitPerMinute));
        } else if ("/api/v1/auth/refresh".equals(path)) {
            rules.add(new BucketRule("auth-refresh-ip:" + resolveRemoteIp(request), Math.max(authLimitPerMinute, 30)));
        } else if ("/api/v1/assessments/start".equals(path) || "/api/v1/assessments/submit".equals(path)) {
            rules.add(new BucketRule("assessment-write:" + resolveUserOrIp(request), actionLimitPerMinute));
        } else if ("/api/v1/roadmaps".equals(path) || (path.startsWith("/api/v1/roadmaps/") && path.endsWith("/regenerate"))) {
            rules.add(new BucketRule("roadmap-write:" + resolveUserOrIp(request), actionLimitPerMinute));
        }

        long now = clockMillis.getAsLong();
        evictIfNeeded(now);

        long maxRetryAfterSeconds = 0L;
        String trippedBucket = null;

        for (BucketRule rule : rules) {
            WindowCounter counter = counters.compute(rule.key(), (k, existing) -> {
                if (existing == null || now - existing.windowStartMs >= WINDOW_MS) {
                    return new WindowCounter(now, new AtomicInteger(1));
                }
                existing.count.incrementAndGet();
                return existing;
            });

            if (counter.count.get() > rule.limit()) {
                long retryAfter = Math.max(1L, (WINDOW_MS - (now - counter.windowStartMs) + 999L) / 1000L);
                if (retryAfter > maxRetryAfterSeconds) {
                    maxRetryAfterSeconds = retryAfter;
                }
                if (trippedBucket == null) {
                    trippedBucket = rule.key().split(":", 2)[0];
                }
            }
        }

        if (trippedBucket != null) {
            log.warn("Security event: rate limit exceeded for bucket={} path={}", trippedBucket, path);

            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", String.valueOf(maxRetryAfterSeconds));
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");

            ApiErrorResponse body = ApiErrorResponse.builder()
                    .status(HttpStatus.TOO_MANY_REQUESTS.value())
                    .code("RATE_LIMIT_EXCEEDED")
                    .message("Too many requests. Please try again in " + maxRetryAfterSeconds + " seconds.")
                    .build();
            objectMapper.writeValue(response.getWriter(), body);
            return;
        }

        filterChain.doFilter(effectiveRequest, response);
    }

    private boolean isRateLimitedPath(String path) {
        return "/api/v1/auth/register".equals(path)
                || "/api/v1/auth/login".equals(path)
                || "/api/v1/auth/refresh".equals(path)
                || "/api/v1/assessments/start".equals(path)
                || "/api/v1/assessments/submit".equals(path)
                || "/api/v1/roadmaps".equals(path)
                || (path.startsWith("/api/v1/roadmaps/") && path.endsWith("/regenerate"));
    }

    private void evictIfNeeded(long now) {
        if (requestTick.incrementAndGet() % 100 == 0 || counters.size() >= MAX_BUCKETS) {
            counters.entrySet().removeIf(entry -> now - entry.getValue().windowStartMs >= WINDOW_MS);
            if (counters.size() >= MAX_BUCKETS) {
                counters.clear();
            }
        }
    }

    private boolean isJsonRequest(HttpServletRequest request) {
        String contentType = request.getContentType();
        return contentType != null && contentType.toLowerCase(Locale.ROOT).contains("application/json");
    }

    private String extractNormalizedEmailHash(byte[] body) {
        if (body == null || body.length == 0) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(body);
            JsonNode emailNode = root.get("email");
            if (emailNode == null || !emailNode.isTextual()) {
                return null;
            }
            String normalized = emailNode.asText().trim().toLowerCase(Locale.ROOT);
            if (normalized.isEmpty()) {
                return null;
            }
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(normalized.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash).substring(0, 16);
        } catch (IOException | NoSuchAlgorithmException ignored) {
            return null;
        }
    }

    private String resolveRemoteIp(HttpServletRequest request) {
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
    }

    private String resolveUserOrIp(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            return user.userId().toString();
        }
        return resolveRemoteIp(request);
    }

    public int getBucketCountForTests() {
        return counters.size();
    }

    public void resetForTests() {
        counters.clear();
    }

    private record BucketRule(String key, int limit) {}

    private record WindowCounter(long windowStartMs, AtomicInteger count) {}

    private static final class CachedBodyHttpServletRequest extends HttpServletRequestWrapper {
        private final byte[] cachedBody;

        CachedBodyHttpServletRequest(HttpServletRequest request, int maxBytes) throws IOException {
            super(request);
            byte[] raw = request.getInputStream().readNBytes(maxBytes + 1);
            if (raw.length > maxBytes) {
                throw new IllegalStateException("Auth request body exceeded max buffer size");
            }
            this.cachedBody = raw;
        }

        byte[] getCachedBody() {
            return cachedBody;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream bais = new ByteArrayInputStream(cachedBody);
            return new ServletInputStream() {
                @Override
                public boolean isFinished() {
                    return bais.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener readListener) {
                    // Synchronous in-memory stream
                }

                @Override
                public int read() {
                    return bais.read();
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }
    }
}
