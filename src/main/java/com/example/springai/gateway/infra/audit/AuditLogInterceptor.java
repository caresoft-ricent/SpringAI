package com.example.springai.gateway.infra.audit;

import com.example.springai.gateway.infra.GatewayRequestAttributes;
import com.example.springai.gateway.infra.auth.RequestPrincipal;
import com.example.springai.gateway.infra.config.GatewayAuditProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 审计日志：以 JSON 记录每次请求。
 */
@Component
public class AuditLogInterceptor implements HandlerInterceptor {

	private final AuditService auditService;
	private final GatewayAuditProperties props;

	public AuditLogInterceptor(AuditService auditService, GatewayAuditProperties props) {
		this.auditService = auditService;
		this.props = props;
	}

	@Override
	public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
		if (!props.isEnabled()) {
			return;
		}

		Object start = request.getAttribute(GatewayRequestAttributes.REQUEST_START_NANOS);
		long durationMs = 0;
		if (start instanceof Long s) {
			durationMs = (System.nanoTime() - s) / 1_000_000;
		}

		String requestId = safeString(request.getAttribute(GatewayRequestAttributes.REQUEST_ID));
		String boardId = safeString(request.getAttribute(GatewayRequestAttributes.BOARD_ID));
		String snapshotHash = safeString(request.getAttribute(GatewayRequestAttributes.SNAPSHOT_HASH));
		String model = safeString(request.getAttribute(GatewayRequestAttributes.MODEL));
		long latencyMs = safeLong(request.getAttribute(GatewayRequestAttributes.LATENCY_MS));
		String errorType = safeString(request.getAttribute(GatewayRequestAttributes.ERROR_TYPE));

		Object p = request.getAttribute(GatewayRequestAttributes.PRINCIPAL);
		String tenantId = (p instanceof RequestPrincipal rp) ? rp.tenantId() : "";
		String userId = (p instanceof RequestPrincipal rp) ? rp.userId() : "";

		boolean success = response.getStatus() < 400;
		if (!success && (errorType == null || errorType.isBlank()) && ex != null) {
			errorType = ex.getClass().getSimpleName();
		}
		if (!success && (errorType == null || errorType.isBlank())) {
			errorType = "HTTP_" + response.getStatus();
		}

		auditService.record(new AuditEvent(
				requestId,
				tenantId,
				userId,
				boardId,
				snapshotHash,
				latencyMs > 0 ? latencyMs : durationMs,
				model,
				success,
				errorType
		));
	}

	private static String safeString(Object v) {
		return v == null ? "" : String.valueOf(v);
	}

	private static long safeLong(Object v) {
		if (v instanceof Number n) {
			return n.longValue();
		}
		try {
			return v == null ? 0L : Long.parseLong(String.valueOf(v));
		}
		catch (Exception ignored) {
			return 0L;
		}
	}
}
