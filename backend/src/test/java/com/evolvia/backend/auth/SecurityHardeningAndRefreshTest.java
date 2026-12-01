package com.evolvia.backend.auth;

import com.evolvia.backend.auth.repository.RefreshTokenRepository;
import com.evolvia.backend.config.RateLimitingFilter;
import com.evolvia.backend.profile.repository.StudentProfileRepository;
import com.evolvia.backend.user.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityHardeningAndRefreshTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private StudentProfileRepository profileRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RateLimitingFilter rateLimitingFilter;
    @org.springframework.beans.factory.annotation.Value("${app.rate-limit.auth-per-minute}") private int authLimit;

    @BeforeEach
    void setUp() {
        clean();
        rateLimitingFilter.resetForTests();
    }

    @AfterEach
    void tearDown() {
        clean();
        rateLimitingFilter.resetForTests();
    }

    private void clean() {
        refreshTokenRepository.deleteAll();
        profileRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Login sets HttpOnly refresh cookie; refresh rotates token; reuse revokes entire family")
    void refreshRotationAndReuseDetection() throws Exception {
        registerStudent("refresh@evolvia.dev");

        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "refresh@evolvia.dev",
                                "password", "StrongPassword123!"
                        ))))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andReturn();

        Cookie initialCookie = loginRes.getResponse().getCookie("evolvia_refresh");
        assertNotNull(initialCookie);

        // First refresh succeeds and rotates token
        MvcResult refreshRes = mockMvc.perform(post("/api/v1/auth/refresh")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .cookie(initialCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.email").value("refresh@evolvia.dev"))
                .andReturn();

        Cookie rotatedCookie = refreshRes.getResponse().getCookie("evolvia_refresh");
        assertNotNull(rotatedCookie);
        assertNotEquals(initialCookie.getValue(), rotatedCookie.getValue());

        // Replaying initialCookie triggers reuse detection -> 401 and revokes rotatedCookie's family!
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .cookie(initialCookie))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("REFRESH_TOKEN_REUSED"));

        // Even rotatedCookie is now revoked because its family was invalidated
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .cookie(rotatedCookie))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Cookie endpoints reject missing anti-CSRF header, malicious Origin, and cross-site Sec-Fetch-Site")
    void csrfProtectionRejectsCrossSiteAndMissingHeader() throws Exception {
        registerStudent("csrf@evolvia.dev");
        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "csrf@evolvia.dev",
                                "password", "StrongPassword123!"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        Cookie cookie = loginRes.getResponse().getCookie("evolvia_refresh");

        // Missing X-Requested-With -> 403
        mockMvc.perform(post("/api/v1/auth/refresh").cookie(cookie))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_HEADER_MISSING"));

        // Cross-site Sec-Fetch-Site -> 403
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .header("Sec-Fetch-Site", "cross-site")
                        .cookie(cookie))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_REJECTED"));

        // Malicious Origin -> 403 (rejected by CorsFilter before controller)
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .header("Origin", "https://evil.example")
                        .cookie(cookie))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Logout revokes refresh token family and clears cookie")
    void logoutRevokesSession() throws Exception {
        registerStudent("logout@evolvia.dev");

        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "logout@evolvia.dev",
                                "password", "StrongPassword123!"
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        Cookie refreshCookie = loginRes.getResponse().getCookie("evolvia_refresh");
        assertNotNull(refreshCookie);

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .cookie(refreshCookie))
                .andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .cookie(refreshCookie))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Rate limiting returns HTTP 429 with Retry-After after threshold")
    void rateLimitingReturns429() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "email", "nobody@evolvia.dev",
                "password", "WrongPassword123!"
        ));

        for (int i = 0; i < authLimit; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.code").value("RATE_LIMIT_EXCEEDED"));

        // Public health remains accessible
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Forged X-Forwarded-For headers do not bypass login rate limiting")
    void forgedForwardedForDoesNotBypassLoginRateLimit() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "email", "forged-xff@evolvia.dev",
                "password", "WrongPassword123!"
        ));

        for (int i = 0; i < authLimit; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .header("X-Forwarded-For", "198.51.100." + (i + 1) + ", 203.0.113." + (i + 1))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "192.0.2.250")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.code").value("RATE_LIMIT_EXCEEDED"));
    }

    private void registerStudent(String email) throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "StrongPassword123!"
                        ))))
                .andExpect(status().isCreated());
    }
}

