package com.example.springai.gateway.infra.auth;

import java.io.IOException;

import com.example.springai.gateway.infra.GatewayRequestAttributes;
import com.example.springai.gateway.infra.config.GatewayAuthProperties;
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
 * 可插拔鉴权：dev/prod 两种模式，可通过配置开关启用/禁用。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class AuthFilter extends OncePerRequestFilter {

	private final GatewayAuthProperties props;
	private final DevHeaderAuthResolver dev;
	private final ProdJwtAuthResolver prod;

	public AuthFilter(GatewayAuthProperties props, DevHeaderAuthResolver dev, ProdJwtAuthResolver prod) {
		this.props = props;
		this.dev = dev;
		this.prod = prod;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		if (!props.isEnabled()) {
			RequestPrincipal principal = new RequestPrincipal("", "", "");
			request.setAttribute(GatewayRequestAttributes.PRINCIPAL, principal);
			filterChain.doFilter(request, response);
			return;
		}

		RequestPrincipal principal;
		try {
			principal = switch (props.getMode()) {
				case DEV -> dev.resolve(request);
				case PROD -> prod.resolve(request);
			};
		}
		catch (UnauthorizedException e) {
			String requestId = String.valueOf(request.getAttribute(GatewayRequestAttributes.REQUEST_ID));
			response.setStatus(401);
			response.setContentType("application/json;charset=UTF-8");
			response.getWriter().write("{\"error\":{\"code\":\"UNAUTHORIZED\",\"message\":\"" + e.getMessage()
					+ "\",\"requestId\":\"" + requestId + "\"}}");
			return;
		}

		request.setAttribute(GatewayRequestAttributes.PRINCIPAL, principal);
		MDC.put("tenantId", principal.tenantId());
		MDC.put("userId", principal.userId());
		try {
			filterChain.doFilter(request, response);
		}
		finally {
			MDC.remove("tenantId");
			MDC.remove("userId");
		}
	}
}
