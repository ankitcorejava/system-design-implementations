package com.sysdesign.impl.service;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;

import com.sysdesign.impl.config.RateLimiterProperties;
import com.sysdesign.impl.observability.RateLimiterMetrics;


class RedisTokenBucketRateLimiterTest {

    @Test
    void shouldFailOpenWhenRedisDown() {
        StringRedisTemplate template = mock(StringRedisTemplate.class);
        when(template.execute(any(), anyList(), any(), any(), any()))
                .thenThrow(new RedisConnectionFailureException("down"));

        RateLimiterMetrics metrics = new RateLimiterMetrics(new SimpleMeterRegistry());
        RateLimiterProperties props = new RateLimiterProperties();
        props.setFailOpen(true);

        RedisTokenBucketRateLimiter limiter = new RedisTokenBucketRateLimiter(template, metrics, props);

        boolean allowed = limiter.allow("rl:test:api", 5, 1);
        assert allowed;
    }

    @Test
    void shouldFailClosedWhenRedisDownAndFailOpenFalse() {
        StringRedisTemplate template = mock(StringRedisTemplate.class);
        when(template.execute(any(), anyList(), any(), any(), any()))
                .thenThrow(new RedisConnectionFailureException("down"));

        RateLimiterMetrics metrics = new RateLimiterMetrics(new SimpleMeterRegistry());
        RateLimiterProperties props = new RateLimiterProperties();
        props.setFailOpen(false);

        RedisTokenBucketRateLimiter limiter = new RedisTokenBucketRateLimiter(template, metrics, props);

        boolean allowed = limiter.allow("rl:test:api", 5, 1);
        assert !allowed;
    }
}

