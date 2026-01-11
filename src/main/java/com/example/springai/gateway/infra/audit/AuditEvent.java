package com.example.springai.gateway.infra.audit;

public record AuditEvent(
		String requestId,
		String tenantId,
		String userId,
		String boardId,
		String snapshotHash,
		long latencyMs,
		String model,
		boolean success,
		String errorType
) {
}
