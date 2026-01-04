package com.sysdesign.impl.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import com.sysdesign.impl.config.RateLimiterProperties;
import com.sysdesign.impl.observability.RateLimiterMetrics;

import java.util.List;

@Service
public class RedisTokenBucketRateLimiter {

    private static final Logger log = LoggerFactory.getLogger(RedisTokenBucketRateLimiter.class);

    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<Long> script;
    private final RateLimiterMetrics metrics;
    private final RateLimiterProperties props;

    public RedisTokenBucketRateLimiter(StringRedisTemplate redisTemplate,
                                       RateLimiterMetrics metrics,
                                       RateLimiterProperties props) {
        this.redisTemplate = redisTemplate;
        this.metrics = metrics;
        this.props = props;

        this.script = new DefaultRedisScript<>();
        this.script.setResultType(Long.class);
        this.script.setScriptText(LUA_SCRIPT);
    }

    public boolean allow(String key, long capacity, long refillPerSecond) {
        long nowMs = System.currentTimeMillis();

        try {
            Long result = metrics.recordRedisCall(() ->
                    redisTemplate.execute(
                            script,
                            List.of(key),
                            String.valueOf(capacity),
                            String.valueOf(refillPerSecond),
                            String.valueOf(nowMs)
                    )
            );

            boolean allowed = result != null && result == 1L;
            if (allowed) metrics.incAllowed();
            else metrics.incBlocked();

            log.info("rate_limit_decision key={} allowed={} capacity={} refillPerSecond={}",
                    key, allowed, capacity, refillPerSecond);

            return allowed;

        } catch (RedisConnectionFailureException | QueryTimeoutException ex) {
            metrics.incRedisErrors();
            boolean fallback = props.isFailOpen();
            log.warn("redis_unavailable key={} fallbackFailOpen={} reason={}",
                    key, fallback, ex.getClass().getSimpleName());
            // fallback decision
            return fallback;

        } catch (Exception ex) {
            metrics.incRedisErrors();
            boolean fallback = props.isFailOpen();
            log.error("rate_limiter_error key={} fallbackFailOpen={} msg={}",
                    key, fallback, ex.getMessage(), ex);
            return fallback;
        }
    }

    private static final String LUA_SCRIPT = """
            local key = KEYS[1]
            local capacity = tonumber(ARGV[1])
            local refillRate = tonumber(ARGV[2])
            local nowMs = tonumber(ARGV[3])

            local tokens = tonumber(redis.call('HGET', key, 'tokens'))
            local lastRefill = tonumber(redis.call('HGET', key, 'lastRefillMs'))

            if tokens == nil then tokens = capacity end
            if lastRefill == nil then lastRefill = nowMs end

            local elapsedMs = nowMs - lastRefill
            if elapsedMs < 0 then elapsedMs = 0 end

            local refillTokens = math.floor((elapsedMs / 1000) * refillRate)
            if refillTokens > 0 then
              tokens = math.min(capacity, tokens + refillTokens)
              lastRefill = nowMs
            end

            if tokens > 0 then
              tokens = tokens - 1
              redis.call('HSET', key, 'tokens', tokens, 'lastRefillMs', lastRefill)
              redis.call('EXPIRE', key, 3600)
              return 1
            else
              redis.call('HSET', key, 'tokens', tokens, 'lastRefillMs', lastRefill)
              redis.call('EXPIRE', key, 3600)
              return 0
            end
            """;
}


