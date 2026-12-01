package com.messageboard.config;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class AuthRateLimiterTest {

    private final AtomicLong now = new AtomicLong(Instant.parse("2026-01-01T00:00:10Z").toEpochMilli());
    private final Clock clock = new Clock() {
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return Instant.ofEpochMilli(now.get()); }
    };
    private final AuthRateLimiter limiter = new AuthRateLimiter(3, clock);

    @Test
    void allowsUpToTheLimitThenBlocks() {
        assertThat(limiter.tryAcquire("1.1.1.1")).isTrue();
        assertThat(limiter.tryAcquire("1.1.1.1")).isTrue();
        assertThat(limiter.tryAcquire("1.1.1.1")).isTrue();
        assertThat(limiter.tryAcquire("1.1.1.1")).isFalse();
    }

    @Test
    void clientsAreLimitedIndependently() {
        for (int i = 0; i < 3; i++) limiter.tryAcquire("1.1.1.1");
        assertThat(limiter.tryAcquire("1.1.1.1")).isFalse();
        assertThat(limiter.tryAcquire("2.2.2.2")).isTrue();
    }

    @Test
    void resetsInTheNextMinute() {
        for (int i = 0; i < 4; i++) limiter.tryAcquire("1.1.1.1");
        assertThat(limiter.secondsUntilReset()).isEqualTo(50);

        now.addAndGet(50_000);

        assertThat(limiter.tryAcquire("1.1.1.1")).isTrue();
    }

    @Test
    void memoryStaysBoundedUnderAFloodOfDistinctClients() {
        for (int i = 0; i < AuthRateLimiter.MAX_TRACKED_CLIENTS * 3; i++) {
            limiter.tryAcquire("2001:db8::" + i);
        }
        assertThat(limiter.trackedClients()).isLessThanOrEqualTo(AuthRateLimiter.MAX_TRACKED_CLIENTS + 1);
    }
}
