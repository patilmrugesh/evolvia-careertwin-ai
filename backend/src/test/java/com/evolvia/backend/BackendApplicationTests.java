package com.evolvia.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Verifies that the Spring application context loads without errors.
 *
 * <p>This is a "smoke test": if configuration, bean wiring, or component
 * scanning is broken, this test fails immediately, giving fast feedback
 * before running more targeted tests.
 *
 * <p>Uses the test application.yml which disables Flyway and uses H2 in-memory
 * so the test does not require a running PostgreSQL instance.
 */
@SpringBootTest
@ActiveProfiles("test")
class BackendApplicationTests {

    @Test
    void contextLoads() {
        // If the Spring context fails to start, this test fails with a
        // descriptive error message pointing to the misconfigured bean.
    }
}
