package com.evolvia.backend.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Structured request observability filter assigning a correlation ID
 * ({@code X-Request-Id}) and logging method, path, status, and duration.
 *
 * <p>Never logs Authorization headers, cookies, passwords, JWTs, or request bodies.
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final String HEADER_REQUEST_ID = "X-Request-Id";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String incomingId = request.getHeader(HEADER_REQUEST_ID);
        String requestId = (incomingId != null && !incomingId.isBlank() && incomingId.length() <= 64)
                ? incomingId.replaceAll("[^a-zA-Z0-9\\-_]", "")
                : UUID.randomUUID().toString();

        long startMs = System.currentTimeMillis();
        MDC.put("requestId", requestId);
        response.setHeader(HEADER_REQUEST_ID, requestId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            long durationMs = System.currentTimeMillis() - startMs;
            int status = response.getStatus();
            if (!"/actuator/health".equals(request.getRequestURI())) {
                log.info("http_request method={} path={} status={} durationMs={} requestId={}",
                        request.getMethod(), request.getRequestURI(), status, durationMs, requestId);
            }
            MDC.remove("requestId");
        }
    }
}

