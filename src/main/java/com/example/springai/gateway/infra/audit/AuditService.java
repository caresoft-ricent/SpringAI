package com.example.springai.gateway.infra.audit;

public interface AuditService {
	void record(AuditEvent event);
}
