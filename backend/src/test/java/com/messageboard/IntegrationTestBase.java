package com.messageboard;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Base for *IT tests: full Spring context + real Postgres (Testcontainers, needs Docker).
 * The container is started once and shared by every IT class (singleton pattern).
 */
// Flow tests register many users from one IP: lift the per-IP auth limit (AuthRateLimitIT tests it).
@SpringBootTest(properties = "app.security.auth-requests-per-minute=100000")
@AutoConfigureMockMvc
public abstract class IntegrationTestBase {

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    static {
        POSTGRES.start();
    }
}
