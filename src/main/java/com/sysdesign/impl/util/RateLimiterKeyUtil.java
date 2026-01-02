package com.sysdesign.impl.util;


public final class RateLimiterKeyUtil {

    private RateLimiterKeyUtil() {}

    public static String buildKey(String clientId, String api) {
        return "rl:" + clientId + ":" + api;
    }
}

