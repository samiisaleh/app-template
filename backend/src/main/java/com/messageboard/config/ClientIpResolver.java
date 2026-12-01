package com.messageboard.config;

import jakarta.servlet.http.HttpServletRequest;

import java.net.InetAddress;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The real client IP behind a hosting proxy.
 * If the connection comes from a trusted proxy network (private / carrier-grade NAT ranges, e.g. Railway's
 * internal proxies at 100.64.x.x), use the FIRST X-Forwarded-For entry; otherwise use the connection address.
 * Safe only where the host's edge overwrites client-sent X-Forwarded-For. Railway does: a spoofed value is
 * dropped (verified live). Direct internet connections are never trusted.
 */
public final class ClientIpResolver {

    private static final List<String> TRUSTED_PROXY_CIDRS = List.of(
            "10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16", "100.64.0.0/10", "127.0.0.0/8", "::1/128", "fc00::/7");
    private static final Pattern IP_LITERAL = Pattern.compile("^[0-9a-fA-F:.]{2,45}$");

    private ClientIpResolver() {
    }

    public static String resolve(HttpServletRequest request) {
        return resolve(request.getRemoteAddr(), request.getHeader("X-Forwarded-For"));
    }

    static String resolve(String peer, String forwardedFor) {
        if (forwardedFor == null || forwardedFor.isBlank() || !isTrustedProxy(peer)) {
            return peer;
        }
        String first = forwardedFor.split(",")[0].trim();
        return IP_LITERAL.matcher(first).matches() ? first : peer;
    }

    static boolean isTrustedProxy(String ip) {
        try {
            byte[] addr = InetAddress.ofLiteral(ip).getAddress();
            return TRUSTED_PROXY_CIDRS.stream().anyMatch(cidr -> inCidr(addr, cidr));
        } catch (IllegalArgumentException | NullPointerException e) {
            return false;
        }
    }

    private static boolean inCidr(byte[] addr, String cidr) {
        String[] parts = cidr.split("/");
        byte[] net = InetAddress.ofLiteral(parts[0]).getAddress();
        if (net.length != addr.length) {
            return false;
        }
        int bits = Integer.parseInt(parts[1]);
        for (int i = 0; i < bits; i++) {
            int mask = 0x80 >> (i % 8);
            if ((addr[i / 8] & mask) != (net[i / 8] & mask)) {
                return false;
            }
        }
        return true;
    }
}
