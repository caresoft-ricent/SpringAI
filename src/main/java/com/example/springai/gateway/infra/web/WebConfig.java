package com.example.springai.gateway.infra.web;

import com.example.springai.gateway.infra.audit.AuditLogInterceptor;
import com.example.springai.gateway.infra.config.GatewayAuditProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

	private final AuditLogInterceptor auditLogInterceptor;
	private final GatewayAuditProperties auditProperties;

	public WebConfig(AuditLogInterceptor auditLogInterceptor, GatewayAuditProperties auditProperties) {
		this.auditLogInterceptor = auditLogInterceptor;
		this.auditProperties = auditProperties;
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		if (auditProperties.isEnabled()) {
			registry.addInterceptor(this.auditLogInterceptor);
		}
	}
}
