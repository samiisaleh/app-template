package com.messageboard.auth;

import com.messageboard.config.JwtProperties;
import com.messageboard.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

/** Round-trips a token through the real encoder/decoder beans. */
class TokenServiceTest {

    @Test
    void issuedTokenDecodesWithUsernameAndUserId() {
        var config = new SecurityConfig();
        var props = new JwtProperties("test-secret-test-secret-test-secret-123", Duration.ofHours(1));
        var key = config.jwtKey(props, "dev");
        var now = Instant.now();
        var service = new TokenService(config.jwtEncoder(key), props, Clock.fixed(now, ZoneOffset.UTC));

        AppUser user = new AppUser("alice", "hash");
        ReflectionTestUtils.setField(user, "id", 42L);

        Jwt jwt = config.jwtDecoder(key).decode(service.issue(user));

        assertThat(jwt.getSubject()).isEqualTo("alice");
        assertThat(((Number) jwt.getClaim("uid")).longValue()).isEqualTo(42L);
        assertThat(jwt.getExpiresAt()).isEqualTo(now.plus(Duration.ofHours(1)).truncatedTo(java.time.temporal.ChronoUnit.SECONDS));
    }
}
