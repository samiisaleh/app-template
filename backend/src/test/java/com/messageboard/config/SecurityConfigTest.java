package com.messageboard.config;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecurityConfigTest {

    private final SecurityConfig config = new SecurityConfig();

    @Test
    void productionRefusesTheDevJwtSecret() {
        var dev = new JwtProperties(JwtProperties.DEV_SECRET, Duration.ofHours(1));
        assertThatThrownBy(() -> config.jwtKey(dev, "prod"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
    }

    @Test
    void devAllowsTheDevSecretAndProdAllowsARealOne() {
        assertThatCode(() -> config.jwtKey(new JwtProperties(JwtProperties.DEV_SECRET, Duration.ofHours(1)), "dev"))
                .doesNotThrowAnyException();
        assertThatCode(() -> config.jwtKey(new JwtProperties("x".repeat(48), Duration.ofHours(1)), "prod"))
                .doesNotThrowAnyException();
    }
}
