package com.sysdesign.impl.controller;


import org.springframework.web.bind.annotation.*;

import com.sysdesign.impl.model.RateLimitResponse;
import com.sysdesign.impl.service.RedisTokenBucketRateLimiter;
import com.sysdesign.impl.util.RateLimiterKeyUtil;

@RestController
@RequestMapping("/api/ratelimit")
public class RateLimiterController {

    private final RedisTokenBucketRateLimiter rateLimiter;

    public RateLimiterController(RedisTokenBucketRateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    @GetMapping("/check")
    public RateLimitResponse check(
            @RequestParam String clientId,
            @RequestParam String api,
            @RequestParam(defaultValue = "10") long capacity,
            @RequestParam(defaultValue = "2") long refillPerSecond
    ) {
        String key = RateLimiterKeyUtil.buildKey(clientId, api);
        boolean allowed = rateLimiter.allow(key, capacity, refillPerSecond);

        return new RateLimitResponse(clientId, api, allowed);
    }
}

