package com.example.springai.gateway.infra.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LoggingAuditService implements AuditService {

	private static final Logger log = LoggerFactory.getLogger("AUDIT");
	private final ObjectMapper objectMapper;

	public LoggingAuditService(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	@Override
	public void record(AuditEvent event) {
		if (event == null) {
			return;
		}
		try {
			log.info(objectMapper.writeValueAsString(event));
		}
		catch (JsonProcessingException e) {
			log.info("{\"audit_error\":\"json_serialize_failed\"}");
		}
	}
}
