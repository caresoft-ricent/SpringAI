package com.example.springai.gateway.infra.auth;

import java.text.ParseException;
import java.util.Map;
import java.util.Optional;

import com.example.springai.gateway.infra.config.GatewayAuthProperties;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.JWTParser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

/**
 * prod 模式：解析 Bearer JWT（默认仅解析 claims，不强制依赖 JWKS）。
 *
 * 注意：若未配置签名校验，该解析仅用于占位与联调，不应视为真正生产安全实现。
 */
@Component
public class ProdJwtAuthResolver implements AuthResolver {

	private final GatewayAuthProperties props;

	public ProdJwtAuthResolver(GatewayAuthProperties props) {
		this.props = props;
	}

	@Override
	public RequestPrincipal resolve(HttpServletRequest request) {
		String token = resolveBearerToken(request);
		if (token == null || token.isBlank()) {
			if (props.getProd().isRequireJwt()) {
				throw new UnauthorizedException("missing bearer jwt");
			}
			return new RequestPrincipal("", "", "");
		}

		JWTClaimsSet claims;
		try {
			claims = JWTParser.parse(token).getJWTClaimsSet();
		}
		catch (ParseException e) {
			throw new UnauthorizedException("invalid jwt");
		}

		Map<String, Object> map = claims.getClaims();
		String userClaim = props.getProd().getUserClaim();
		String tenantClaim = props.getProd().getTenantClaim();

		String userId = stringifyClaim(map.get(userClaim));
		String tenantId = stringifyClaim(map.get(tenantClaim));

		if (userId.isBlank()) {
			userId = Optional.ofNullable(claims.getSubject()).orElse("");
		}

		if (userId.isBlank() || tenantId.isBlank()) {
			throw new UnauthorizedException("missing required claims");
		}

		return new RequestPrincipal(tenantId, userId, token);
	}

	private static String resolveBearerToken(HttpServletRequest request) {
		String auth = request.getHeader("Authorization");
		if (auth == null) {
			return null;
		}
		auth = auth.trim();
		if (auth.regionMatches(true, 0, "Bearer ", 0, "Bearer ".length())) {
			return auth.substring("Bearer ".length()).trim();
		}
		return null;
	}

	private static String stringifyClaim(Object v) {
		return v == null ? "" : String.valueOf(v).trim();
	}
}
