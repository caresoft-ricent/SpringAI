package com.example.springai.gateway.infra.web;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

import com.example.springai.gateway.infra.GatewayRequestAttributes;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 统一注入 requestId / 计时 / MDC，不依赖鉴权是否启用。
 */
@Component("gatewayRequestContextFilter")
@Order(Ordered.HIGHEST_PRECEDENCE + 5)
public class RequestContextFilter extends OncePerRequestFilter {

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {

		String requestId = Optional.ofNullable(request.getHeader("X-Request-Id"))
				.filter(s -> !s.isBlank())
				.orElseGet(() -> UUID.randomUUID().toString());

		request.setAttribute(GatewayRequestAttributes.REQUEST_ID, requestId);
		request.setAttribute(GatewayRequestAttributes.REQUEST_START_NANOS, System.nanoTime());
		response.setHeader("X-Request-Id", requestId);

		MDC.put("requestId", requestId);
		try {
			filterChain.doFilter(request, response);
		}
		finally {
			MDC.remove("requestId");
		}
	}
}
