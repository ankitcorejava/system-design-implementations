package com.sysdesign.impl.model;

public class RateLimitResponse {

    private String clientId;
    private String api;
    private boolean allowed;

    public RateLimitResponse(String clientId, String api, boolean allowed) {
        this.clientId = clientId;
        this.api = api;
        this.allowed = allowed;
    }

    public String getClientId() {
        return clientId;
    }

    public String getApi() {
        return api;
    }

    public boolean isAllowed() {
        return allowed;
    }
}

