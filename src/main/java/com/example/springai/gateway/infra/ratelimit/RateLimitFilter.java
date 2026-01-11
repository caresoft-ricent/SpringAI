package com.example.springai.gateway.infra.ratelimit;

import java.io.IOException;

import com.example.springai.gateway.infra.GatewayRequestAttributes;
import com.example.springai.gateway.infra.auth.RequestPrincipal;
import com.example.springai.gateway.infra.config.GatewayRateLimitProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 限流占位：每用户每分钟，内存计数窗口。
 *
 * 注意：生产环境应替换为 Redis/Envoy/Gateway 等具备分布式能力的限流。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class RateLimitFilter extends OncePerRequestFilter {

	private final GatewayRateLimitProperties props;
	private final RateLimiter rateLimiter;

	public RateLimitFilter(GatewayRateLimitProperties props, RateLimiter rateLimiter) {
		this.props = props;
		this.rateLimiter = rateLimiter;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		if (!props.isEnabled() || props.getPerUserPerMinute() <= 0) {
			filterChain.doFilter(request, response);
			return;
		}

		Object p = request.getAttribute(GatewayRequestAttributes.PRINCIPAL);
		String tenantId = (p instanceof RequestPrincipal rp) ? rp.tenantId() : "";
		String userId = (p instanceof RequestPrincipal rp) ? rp.userId() : "";

		if (!rateLimiter.allow(tenantId, userId)) {
			String requestId = String.valueOf(request.getAttribute(GatewayRequestAttributes.REQUEST_ID));
			response.setStatus(429);
			response.setContentType("application/json;charset=UTF-8");
			response.getWriter().write("{\"error\":{\"code\":\"RATE_LIMITED\",\"message\":\"too many requests\",\"requestId\":\"" + requestId + "\"}}");
			return;
		}

		filterChain.doFilter(request, response);
	}

}
