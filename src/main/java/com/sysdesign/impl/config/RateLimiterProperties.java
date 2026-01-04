package com.sysdesign.impl.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "ratelimiter")
public class RateLimiterProperties {
    /**
     * If true => allow traffic when Redis is down (safer for UX)
     * If false => block traffic when Redis is down (safer for security)
     */
    private boolean failOpen = true;

    public boolean isFailOpen() {
        return failOpen;
    }

    public void setFailOpen(boolean failOpen) {
        this.failOpen = failOpen;
    }
}

