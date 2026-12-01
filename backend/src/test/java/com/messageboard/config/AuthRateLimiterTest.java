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
    void floodOfNewClientsIsRefusedWithoutResettingExistingOnes() {
        for (int i = 0; i < 4; i++) limiter.tryAcquire("1.1.1.1"); // 1.1.1.1 is over its limit
        for (int i = 0; i < AuthRateLimiter.MAX_TRACKED_CLIENTS * 2; i++) {
            limiter.tryAcquire("10." + (i / 65536) + "." + (i / 256 % 256) + "." + (i % 256));
        }

        assertThat(limiter.trackedClients()).isLessThanOrEqualTo(AuthRateLimiter.MAX_TRACKED_CLIENTS);
        assertThat(limiter.tryAcquire("1.1.1.1")).isFalse();      // its counter was NOT reset
        assertThat(limiter.tryAcquire("9.9.9.9")).isFalse();      // newcomers wait while full (fail closed)

        now.addAndGet(60_000);                                    // next minute: stale entries are purged
        assertThat(limiter.tryAcquire("9.9.9.9")).isTrue();
    }

    @Test
    void ipv6ClientsAreGroupedByTheirSlash64Network() {
        assertThat(AuthRateLimiter.clientKey("2001:db8:aa:bb:1:2:3:4")).isEqualTo("2001:db8:aa:bb::/64");
        assertThat(AuthRateLimiter.clientKey("2001:DB8:aa:bb::99")).isEqualTo("2001:db8:aa:bb::/64");
        assertThat(AuthRateLimiter.clientKey("2001:db8::1")).isEqualTo("2001:db8:0:0::/64");
        assertThat(AuthRateLimiter.clientKey("203.0.113.7")).isEqualTo("203.0.113.7");

        for (int i = 0; i < 3; i++) limiter.tryAcquire("2001:db8:aa:bb::" + i);
        assertThat(limiter.tryAcquire("2001:db8:aa:bb::ffff")).isFalse(); // rotating within the /64 doesn't help
    }
}
