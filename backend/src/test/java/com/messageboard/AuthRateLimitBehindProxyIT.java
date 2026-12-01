package com.messageboard;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Over real HTTP (MockMvc skips Tomcat's RemoteIpValve). The test client connects from 127.0.0.1,
 * which Tomcat treats as a trusted internal proxy, so X-Forwarded-For identifies the real client.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.security.auth-requests-per-minute=2")
class AuthRateLimitBehindProxyIT {

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = IntegrationTestBase.POSTGRES;

    @LocalServerPort
    int port;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void eachForwardedClientGetsItsOwnLimit() throws Exception {
        assertThat(login("203.0.113.1")).isEqualTo(401);
        assertThat(login("203.0.113.1")).isEqualTo(401);
        assertThat(login("203.0.113.1")).isEqualTo(429); // that client is over its limit...

        assertThat(login("203.0.113.2")).isEqualTo(401); // ...but another user behind the same proxy is not
    }

    private int login(String clientIp) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auth/login"))
                .header("Content-Type", "application/json")
                .header("X-Forwarded-For", clientIp)
                .POST(HttpRequest.BodyPublishers.ofString("{\"username\":\"nobody\",\"password\":\"wrong-password\"}"))
                .build();
        return http.send(req, HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}
