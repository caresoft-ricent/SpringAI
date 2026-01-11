package com.example.springai.gateway.infra.auth;

public record RequestPrincipal(
		String tenantId,
		String userId,
		String token
) {
}
