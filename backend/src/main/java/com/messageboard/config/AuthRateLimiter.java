package com.messageboard.config;

import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fixed one-minute window per client. In-memory, so limits are per app instance:
 * fine for one instance; move to Redis/DB if the app ever runs several.
 * IPv6 clients are grouped by /64 (one household/device network), so rotating addresses doesn't help.
 * Memory is capped: when full of current-minute clients, NEW clients are refused until the minute
 * ends (fail closed), so a flood can neither exhaust memory nor reset anyone's counter.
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
    public boolean tryAcquire(String clientIp) {
        String key = clientKey(clientIp);
        long minute = clock.millis() / 60_000;
        if (!windows.containsKey(key) && windows.size() >= MAX_TRACKED_CLIENTS) {
            windows.values().removeIf(w -> w.minute() < minute);
            if (windows.size() >= MAX_TRACKED_CLIENTS) {
                return false; // full of active clients: fail closed for newcomers this minute
            }
        }
        Window w = windows.merge(key, new Window(minute, 1),
                (old, fresh) -> old.minute() == minute ? new Window(minute, old.count() + 1) : fresh);
        return w.count() <= perMinute;
    }

    /** IPv4 as-is; IPv6 reduced to its /64 network prefix. */
    static String clientKey(String ip) {
        if (ip == null || !ip.contains(":")) {
            return ip;
        }
        String[] groups = ip.split(":", -1);
        if (ip.contains("::")) { // expand the zero run so the first four groups are correct
            int missing = 8 - (int) java.util.Arrays.stream(groups).filter(g -> !g.isEmpty()).count();
            StringBuilder full = new StringBuilder();
            for (String g : groups) {
                if (g.isEmpty()) {
                    if (missing > 0) { full.append("0:".repeat(missing)); missing = 0; }
                } else {
                    full.append(g).append(':');
                }
            }
            groups = full.toString().split(":");
        }
        return String.join(":", java.util.Arrays.copyOf(groups, 4)).toLowerCase() + "::/64";
    }

    int trackedClients() {
        return windows.size();
    }

    /** Seconds until the current window ends (for the Retry-After header). */
    public long secondsUntilReset() {
        return 60 - (clock.millis() / 1000) % 60;
    }
}
