package com.sysdesign.impl.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

@Component
public class RateLimiterMetrics {

    private final Counter allowed;
    private final Counter blocked;
    private final Counter redisErrors;
    private final Timer redisLatency;

    public RateLimiterMetrics(MeterRegistry registry) {
        this.allowed = Counter.builder("ratelimiter_requests_allowed_total")
                .description("Total allowed requests")
                .register(registry);

        this.blocked = Counter.builder("ratelimiter_requests_blocked_total")
                .description("Total blocked requests")
                .register(registry);

        this.redisErrors = Counter.builder("ratelimiter_redis_errors_total")
                .description("Total Redis errors")
                .register(registry);

        this.redisLatency = Timer.builder("ratelimiter_redis_latency")
                .description("Redis call latency for rate limiter")
                .publishPercentileHistogram()
                .register(registry);
    }

    public void incAllowed() { allowed.increment(); }
    public void incBlocked() { blocked.increment(); }
    public void incRedisErrors() { redisErrors.increment(); }

    public <T> T recordRedisCall(java.util.concurrent.Callable<T> c) throws Exception {
        return redisLatency.recordCallable(c);
    }
}
