package com.example.springai.gateway.infra.auth;

import java.util.Optional;

import com.example.springai.gateway.infra.config.GatewayAuthProperties;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

/**
 * dev 模式：允许通过 X-Debug-User / X-Debug-Tenant 模拟登录。
 */
@Component
public class DevHeaderAuthResolver implements AuthResolver {

	private final GatewayAuthProperties props;

	public DevHeaderAuthResolver(GatewayAuthProperties props) {
		this.props = props;
	}

	@Override
	public RequestPrincipal resolve(HttpServletRequest request) {
		String tenantId = Optional.ofNullable(request.getHeader("X-Debug-Tenant"))
				.filter(s -> !s.isBlank())
				.or(() -> Optional.ofNullable(request.getHeader("X-Tenant-Id")).filter(s -> !s.isBlank()))
				.orElse(props.getDev().getDefaultTenantId());

		String userId = Optional.ofNullable(request.getHeader("X-Debug-User"))
				.filter(s -> !s.isBlank())
				.or(() -> Optional.ofNullable(request.getHeader("X-User-Id")).filter(s -> !s.isBlank()))
				.orElse(props.getDev().getDefaultUserId());

		String token = Optional.ofNullable(request.getHeader("X-Auth-Token"))
				.filter(s -> !s.isBlank())
				.orElse("");

		return new RequestPrincipal(tenantId, userId, token);
	}
}
