package com.evolvia.backend.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Security integration tests verifying the V0.1 route authorisation rules.
 *
 * <p>These tests do NOT require a running PostgreSQL; they use the test
 * application.yml with Flyway disabled and H2 in-memory mode.
 *
 * <p>Test scope (V0.1):
 * <ul>
 *   <li>Health endpoint is publicly accessible (200 response).</li>
 *   <li>All other API paths return 401 when no token is supplied.</li>
 *   <li>CORS is configured and responding to preflight requests.</li>
 * </ul>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    // ── Health endpoint (public) ─────────────────────────────────────────

    @Test
    @DisplayName("GET /actuator/health is publicly accessible without authentication")
    void healthEndpoint_isPublic() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    // ── Protected routes return 401 without credentials ──────────────────

    @Test
    @DisplayName("GET /api/v1/profile returns 401 without authentication token")
    void protectedRoute_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType("application/json;charset=UTF-8"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("GET /api/v1/careers returns 401 without authentication token")
    void protectedRoute_careers_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/careers"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    // ── CORS preflight ───────────────────────────────────────────────────

    @Test
    @DisplayName("OPTIONS preflight from allowed origin returns CORS headers")
    void cors_preflightFromAllowedOrigin_returnsCorsHeaders() throws Exception {
        mockMvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .options("/actuator/health")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET")
        )
                .andExpect(status().isOk())
                .andExpect(header().string(
                        "Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    @Test
    @DisplayName("OPTIONS preflight from disallowed origin is rejected")
    void cors_preflightFromDisallowedOrigin_isForbidden() throws Exception {
        mockMvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .options("/actuator/health")
                        .header("Origin", "http://evil.example.com")
                        .header("Access-Control-Request-Method", "GET")
        )
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}

