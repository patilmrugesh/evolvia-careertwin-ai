package com.evolvia.backend.config;

import com.evolvia.backend.common.dto.ApiErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.cors.CorsConfigurationSource;

import java.io.IOException;

/**
 * Spring Security configuration for Evolvia.
 *
 * <p>V0.1 security posture:
 * <ul>
 *   <li>CSRF disabled – the API is stateless (bearer tokens, no cookies).</li>
 *   <li>Sessions not created – STATELESS policy enforces that Spring Security
 *       never creates an HTTP session, which is correct for a JWT API.</li>
 *   <li>CORS delegated to {@link CorsConfig#corsConfigurationSource()} – the
 *       only authoritative CORS configuration point.</li>
 *   <li>Public routes: {@code /actuator/health} only.  Every other path
 *       requires authentication.  This "deny by default" posture is
 *       intentional; routes will be explicitly opened as features are
 *       implemented in later milestones.</li>
 *   <li>Custom 401/403 handlers return JSON in the standard API error format
 *       so the frontend can parse them uniformly.</li>
 * </ul>
 *
 * <p>JWT filter will be inserted here in V0.2.
 */
@Slf4j
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CorsConfigurationSource corsConfigurationSource;
    private final ObjectMapper objectMapper;

    // ── Beans ────────────────────────────────────────────────────────────

    /**
     * BCrypt password encoder – strength factor 12.
     * Declared here so it is available project-wide without circular
     * dependencies.  Used by the auth service in V0.2.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    // ── Filter chain ─────────────────────────────────────────────────────

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // ── CORS ──────────────────────────────────────────────────────
            // Use the CorsConfigurationSource bean from CorsConfig.
            // This is the single source of truth for allowed origins.
            .cors(cors -> cors.configurationSource(corsConfigurationSource))

            // ── CSRF ──────────────────────────────────────────────────────
            // Disabled: the API is stateless; there are no session cookies
            // that CSRF could exploit.  Bearer tokens are not vulnerable
            // to CSRF by design.
            .csrf(AbstractHttpConfigurer::disable)

            // ── Sessions ──────────────────────────────────────────────────
            // STATELESS: Spring Security must never create an HTTP session.
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            // ── Route authorisation ───────────────────────────────────────
            .authorizeHttpRequests(auth -> auth
                // Health endpoint is public: used by Docker healthchecks,
                // load balancers, and the frontend connectivity indicator.
                .requestMatchers("/actuator/health").permitAll()

                // Every other request requires a valid, authenticated
                // principal.  Routes are opened explicitly in later
                // milestones (register/login in V0.2, etc.).
                .anyRequest().authenticated()
            )

            // ── Error responses ───────────────────────────────────────────
            // Return JSON error bodies instead of Spring's default HTML
            // error pages, so the frontend receives parseable responses.
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(unauthorizedEntryPoint())
                .accessDeniedHandler(forbiddenHandler())
            );

        // JWT filter will be added in V0.2 before the UsernamePasswordAuthenticationFilter.

        return http.build();
    }

    // ── Error handlers ────────────────────────────────────────────────────

    /**
     * Returns HTTP 401 with a JSON body when no valid credentials are supplied.
     */
    private AuthenticationEntryPoint unauthorizedEntryPoint() {
        return (HttpServletRequest request, HttpServletResponse response, org.springframework.security.core.AuthenticationException ex) ->
                writeError(response, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required");
    }

    /**
     * Returns HTTP 403 with a JSON body when credentials are valid but the
     * principal lacks the required authority.
     */
    private AccessDeniedHandler forbiddenHandler() {
        return (HttpServletRequest request, HttpServletResponse response, org.springframework.security.access.AccessDeniedException ex) ->
                writeError(response, HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied");
    }

    private void writeError(HttpServletResponse response,
                            HttpStatus status,
                            String code,
                            String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        ApiErrorResponse body = ApiErrorResponse.builder()
                .status(status.value())
                .code(code)
                .message(message)
                .build();

        objectMapper.writeValue(response.getWriter(), body);
    }
}

