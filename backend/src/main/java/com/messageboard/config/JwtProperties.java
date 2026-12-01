package com.messageboard.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("app.jwt")
public record JwtProperties(String secret, Duration ttl) {

    /** The default in application.yml. Fine locally; startup fails if APP_ENV=prod still uses it. */
    public static final String DEV_SECRET = "dev-only-secret-change-me-dev-only-secret-change-me";
}
