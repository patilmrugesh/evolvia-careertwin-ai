package com.evolvia.backend.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RateLimitingFilterTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private MockHttpServletRequest loginRequest(String remoteAddr, String email, String xffHeader) {
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        req.setRemoteAddr(remoteAddr);
        req.setContentType("application/json");
        if (xffHeader != null) {
            req.addHeader("X-Forwarded-For", xffHeader);
        }
        String json = "{\"email\":\"" + email + "\",\"password\":\"WrongPassword123!\"}";
        req.setContent(json.getBytes(StandardCharsets.UTF_8));
        return req;
    }

    @Test
    @DisplayName("Forged X-Forwarded-For headers (single and multi-hop) cannot bypass IP or account rate limits")
    void forgedForwardedHeadersCannotBypass() throws Exception {
        AtomicLong clock = new AtomicLong(1_000_000L);
        RateLimitingFilter filter = new RateLimitingFilter(
                objectMapper, true, 5, 3, 20, 10, clock::get
        );

        FilterChain passThrough = (req, res) -> ((MockHttpServletResponse) res).setStatus(401);

        // 3 attempts with rotating forged X-Forwarded-For (single & multi-hop) succeed to controller (401)
        for (int i = 0; i < 3; i++) {
            MockHttpServletResponse res = new MockHttpServletResponse();
            String xff = i == 0 ? "198.51.100.1" : "198.51.100." + i + ", 203.0.113." + (i + 10);
            filter.doFilter(loginRequest("10.0.0.1", "Student@Evolvia.dev", xff), res, passThrough);
            assertEquals(401, res.getStatus());
        }

        // 4th attempt with yet another forged X-Forwarded-For AND a different remoteAddr still hits 429 via account bucket
        MockHttpServletResponse blocked = new MockHttpServletResponse();
        filter.doFilter(loginRequest("10.0.0.99", "  student@evolvia.dev ", "192.0.2.55, 198.51.100.99"), blocked, passThrough);
        assertEquals(429, blocked.getStatus());
        assertNotNull(blocked.getHeader("Retry-After"));
        assertTrue(Integer.parseInt(blocked.getHeader("Retry-After")) >= 1);
        assertTrue(blocked.getContentAsString().contains("RATE_LIMIT_EXCEEDED"));
    }

    @Test
    @DisplayName("Throttling one account does not block another legitimate student, and window expires after 60s")
    void accountIsolationAndWindowExpiration() throws Exception {
        AtomicLong clock = new AtomicLong(2_000_000L);
        RateLimitingFilter filter = new RateLimitingFilter(
                objectMapper, true, 10, 2, 20, 10, clock::get
        );
        FilterChain okChain = (req, res) -> ((MockHttpServletResponse) res).setStatus(200);

        // Exhaust Alice's account bucket (2 requests)
        for (int i = 0; i < 2; i++) {
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(loginRequest("203.0.113.10", "alice@evolvia.dev", null), res, okChain);
            assertEquals(200, res.getStatus());
        }
        MockHttpServletResponse aliceBlocked = new MockHttpServletResponse();
        filter.doFilter(loginRequest("203.0.113.10", "alice@evolvia.dev", null), aliceBlocked, okChain);
        assertEquals(429, aliceBlocked.getStatus());

        // Bob on the same shared college NAT IP is NOT blocked
        MockHttpServletResponse bobRes = new MockHttpServletResponse();
        filter.doFilter(loginRequest("203.0.113.10", "bob@evolvia.dev", null), bobRes, okChain);
        assertEquals(200, bobRes.getStatus());

        // Advance clock past 60s window -> Alice can authenticate again
        clock.addAndGet(60_001L);
        MockHttpServletResponse aliceRecovered = new MockHttpServletResponse();
        filter.doFilter(loginRequest("203.0.113.10", "alice@evolvia.dev", null), aliceRecovered, okChain);
        assertEquals(200, aliceRecovered.getStatus());
    }

    @Test
    @DisplayName("Global auth burst limit blocks distributed attacks across rotating IPs and accounts")
    void globalAuthBurstLimitEnforced() throws Exception {
        AtomicLong clock = new AtomicLong(3_000_000L);
        RateLimitingFilter filter = new RateLimitingFilter(
                objectMapper, true, 10, 10, 4, 10, clock::get
        );
        FilterChain passThrough = (req, res) -> ((MockHttpServletResponse) res).setStatus(401);

        for (int i = 0; i < 4; i++) {
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(loginRequest("198.51.100." + i, "user" + i + "@evolvia.dev", null), res, passThrough);
            assertEquals(401, res.getStatus());
        }

        MockHttpServletResponse blocked = new MockHttpServletResponse();
        filter.doFilter(loginRequest("198.51.100.99", "fresh@evolvia.dev", null), blocked, passThrough);
        assertEquals(429, blocked.getStatus());
        assertNotNull(blocked.getHeader("Retry-After"));
    }

    @Test
    @DisplayName("Rate-limiter storage remains strictly bounded below 10,000 buckets and preserves request body")
    void boundedStorageAndBodyPreservation() throws Exception {
        AtomicLong clock = new AtomicLong(4_000_000L);
        RateLimitingFilter filter = new RateLimitingFilter(
                objectMapper, true, 100, 100, 100_000, 100, clock::get
        );

        FilterChain bodyReadingChain = (req, res) -> {
            byte[] bytes = req.getInputStream().readAllBytes();
            assertTrue(new String(bytes, StandardCharsets.UTF_8).contains("email"));
            ((MockHttpServletResponse) res).setStatus(200);
        };

        for (int i = 0; i < 4_000; i++) {
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(loginRequest("10.1." + (i / 250) + "." + (i % 250), "u" + i + "@evolvia.dev", null), res, bodyReadingChain);
            assertEquals(200, res.getStatus());
        }

        assertTrue(filter.getBucketCountForTests() < 10_000, "Buckets must remain bounded below 10,000");
    }
}
