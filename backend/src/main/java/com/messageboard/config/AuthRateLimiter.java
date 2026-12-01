package com.messageboard.config;

import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fixed one-minute window per client key (IP). In-memory, so limits are per app instance:
 * fine for one instance; move to Redis/DB if the app ever runs several.
 */
public class AuthRateLimiter {

    private record Window(long minute, int count) {
    }

    static final int MAX_TRACKED_CLIENTS = 10_000;

    private final int perMinute;
    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public AuthRateLimiter(int perMinute, Clock clock) {
        this.perMinute = perMinute;
        this.clock = clock;
    }

    /** Records an attempt; returns false if this client is over its limit for the current minute. */
    public boolean tryAcquire(String clientKey) {
        long minute = clock.millis() / 60_000;
        if (windows.size() > MAX_TRACKED_CLIENTS) {
            windows.values().removeIf(w -> w.minute() < minute);
            if (windows.size() > MAX_TRACKED_CLIENTS) {
                windows.clear(); // hard memory cap: a flood of distinct IPs can't grow the map without bound
            }
        }
        Window w = windows.merge(clientKey, new Window(minute, 1),
                (old, fresh) -> old.minute() == minute ? new Window(minute, old.count() + 1) : fresh);
        return w.count() <= perMinute;
    }

    int trackedClients() {
        return windows.size();
    }

    /** Seconds until the current window ends (for the Retry-After header). */
    public long secondsUntilReset() {
        return 60 - (clock.millis() / 1000) % 60;
    }
}
