package com.evolvia.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * CORS configuration for the Evolvia API.
 *
 * <p>Design decisions:
 * <ul>
 *   <li>Allowed origins are read from {@code app.cors.allowed-origins} in
 *       application.yml, which is itself injected from the
 *       {@code CORS_ALLOWED_ORIGINS} environment variable.  This means no
 *       origin is ever hardcoded.</li>
 *   <li>Only the HTTP methods actually used by the API are allowed.  OPTIONS
 *       is required for the browser preflight request.</li>
 *   <li>Credentials (cookies) are intentionally NOT allowed – the API is
 *       bearer-token only as defined in ARCHITECTURE.md.</li>
 *   <li>Max-age caches the preflight for 30 minutes to reduce round trips.</li>
 * </ul>
 *
 * <p>This bean is consumed by {@link SecurityConfig} via
 * {@code http.cors(c -> c.configurationSource(corsConfigurationSource()))}.
 */
@Configuration
public class CorsConfig {

    @Value("${app.cors.allowed-origins}")
    private String allowedOrigins;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        // Parse comma-separated origins from env var.
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
        config.setAllowedOrigins(origins);

        // Only methods used by the REST API + OPTIONS for preflight.
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));

        // Allow Authorization header so the browser can send bearer tokens.
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));

        // Expose no response headers to the browser beyond defaults.
        config.setExposedHeaders(List.of());

        // Bearer-token auth; cookies never involved.
        config.setAllowCredentials(false);

        // Cache preflight for 30 minutes (reduces round trips).
        config.setMaxAge(1800L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}

