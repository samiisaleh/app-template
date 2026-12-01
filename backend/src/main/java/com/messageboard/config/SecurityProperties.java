package com.messageboard.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** app.security.* settings. */
@ConfigurationProperties("app.security")
public record SecurityProperties(@DefaultValue("10") int authRequestsPerMinute) {
}
