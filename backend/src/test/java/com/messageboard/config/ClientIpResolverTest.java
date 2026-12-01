package com.messageboard.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ClientIpResolverTest {

    @Test
    void behindRailwaysProxyTheFirstForwardedAddressIsTheClient() {
        // Real values observed on Railway: peer is an internal 100.64.x proxy; the edge writes "client, edge".
        assertThat(ClientIpResolver.resolve("100.64.0.3", "160.79.106.18, 152.233.30.101")).isEqualTo("160.79.106.18");
    }

    @Test
    void directInternetConnectionsCannotSpoofTheirAddress() {
        assertThat(ClientIpResolver.resolve("203.0.113.9", "6.6.6.6")).isEqualTo("203.0.113.9");
    }

    @Test
    void fallsBackToThePeerWithoutAUsableHeader() {
        assertThat(ClientIpResolver.resolve("10.1.2.3", null)).isEqualTo("10.1.2.3");
        assertThat(ClientIpResolver.resolve("10.1.2.3", "  ")).isEqualTo("10.1.2.3");
        assertThat(ClientIpResolver.resolve("10.1.2.3", "<script>, 1.2.3.4")).isEqualTo("10.1.2.3");
    }

    @Test
    void recognisesTrustedProxyRanges() {
        assertThat(ClientIpResolver.isTrustedProxy("100.64.0.1")).isTrue();     // carrier-grade NAT (Railway)
        assertThat(ClientIpResolver.isTrustedProxy("100.127.255.255")).isTrue();
        assertThat(ClientIpResolver.isTrustedProxy("100.128.0.1")).isFalse();
        assertThat(ClientIpResolver.isTrustedProxy("172.31.0.1")).isTrue();
        assertThat(ClientIpResolver.isTrustedProxy("172.32.0.1")).isFalse();
        assertThat(ClientIpResolver.isTrustedProxy("::1")).isTrue();
        assertThat(ClientIpResolver.isTrustedProxy("8.8.8.8")).isFalse();
        assertThat(ClientIpResolver.isTrustedProxy("not-an-ip")).isFalse();
    }
}
