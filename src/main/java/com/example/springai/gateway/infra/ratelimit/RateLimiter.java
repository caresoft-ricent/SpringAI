package com.example.springai.gateway.infra.ratelimit;

public interface RateLimiter {
	boolean allow(String tenantId, String userId);
}
