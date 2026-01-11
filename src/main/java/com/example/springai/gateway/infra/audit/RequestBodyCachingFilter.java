package com.example.springai.gateway.infra.audit;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;

import com.example.springai.gateway.infra.config.GatewayAuditProperties;

/**
 * 为审计日志计算 request hash 提供请求体缓存能力。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestBodyCachingFilter extends OncePerRequestFilter {

	private final GatewayAuditProperties auditProperties;

	public RequestBodyCachingFilter(GatewayAuditProperties auditProperties) {
		this.auditProperties = auditProperties;
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return !auditProperties.isEnabled();
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {

		ContentCachingRequestWrapper wrapper = new ContentCachingRequestWrapper(request);
		filterChain.doFilter(wrapper, response);
	}
}
