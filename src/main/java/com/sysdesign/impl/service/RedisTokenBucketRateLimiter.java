package com.sysdesign.impl.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RedisTokenBucketRateLimiter {

    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<Long> script;

    public RedisTokenBucketRateLimiter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.script = new DefaultRedisScript<>();
        this.script.setResultType(Long.class);
        this.script.setScriptText(LUA_SCRIPT);
    }

    /**
     * @return 1 if allowed, 0 if blocked
     */
    public boolean allow(String key, long capacity, long refillPerSecond) {
        long nowMs = System.currentTimeMillis();
        Long result = redisTemplate.execute(
                script,
                List.of(key),
                String.valueOf(capacity),
                String.valueOf(refillPerSecond),
                String.valueOf(nowMs)
        );

        return result != null && result == 1L;
    }

    /**
     * Redis Hash fields:
     *  - tokens
     *  - lastRefillMs
     *
     * KEYS[1] = bucket key
     * ARGV[1] = capacity
     * ARGV[2] = refillRatePerSecond
     * ARGV[3] = nowMs
     */
    private static final String LUA_SCRIPT = """
            local key = KEYS[1]
            local capacity = tonumber(ARGV[1])
            local refillRate = tonumber(ARGV[2])
            local nowMs = tonumber(ARGV[3])

            local tokens = tonumber(redis.call('HGET', key, 'tokens'))
            local lastRefill = tonumber(redis.call('HGET', key, 'lastRefillMs'))

            if tokens == nil then
              tokens = capacity
            end

            if lastRefill == nil then
              lastRefill = nowMs
            end

            local elapsedMs = nowMs - lastRefill
            if elapsedMs < 0 then
              elapsedMs = 0
            end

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

