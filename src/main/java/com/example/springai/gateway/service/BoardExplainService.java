package com.example.springai.gateway.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import com.example.springai.gateway.api.dto.BoardExplainResult;
import com.example.springai.gateway.api.dto.DashboardSnapshot;
import com.example.springai.gateway.infra.GatewayRequestAttributes;
import com.example.springai.gateway.infra.auth.RequestPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.WebUtils;

@Service
public class BoardExplainService {

	private final MockBoardExplainer mock;
	private final SpringAiBoardExplainer springAi;
	private final ObjectMapper objectMapper;

	public BoardExplainService(MockBoardExplainer mock, SpringAiBoardExplainer springAi, ObjectMapper objectMapper) {
		this.mock = mock;
		this.springAi = springAi;
		this.objectMapper = objectMapper;
	}

	public BoardExplainResult explain(DashboardSnapshot snapshot, HttpServletRequest request) {
		RequestPrincipal principal = (RequestPrincipal) request.getAttribute(GatewayRequestAttributes.PRINCIPAL);
		String requestId = String.valueOf(request.getAttribute(GatewayRequestAttributes.REQUEST_ID));

		String snapshotHash = computeSnapshotHash(snapshot);
		request.setAttribute(GatewayRequestAttributes.SNAPSHOT_HASH, snapshotHash);

		int inputTokensEstimated = estimateTokens(snapshot);

		BoardExplainer.ExplainContext context = new BoardExplainer.ExplainContext(requestId, snapshotHash, inputTokensEstimated);

		// 选择具体实现：根据各自内部的 gateway.ai.mode 开关
		BoardExplainResult result;
		try {
			result = springAi.explain(snapshot, principal, context);
		}
		catch (IllegalStateException ignored) {
			result = mock.explain(snapshot, principal, context);
		}

		if (result != null && result.meta() != null) {
			request.setAttribute(GatewayRequestAttributes.MODEL, result.meta().model());
			request.setAttribute(GatewayRequestAttributes.LATENCY_MS, result.meta().latencyMs());
		}

		return result;
	}

	private int estimateTokens(DashboardSnapshot snapshot) {
		try {
			byte[] body = objectMapper.writeValueAsBytes(snapshot);
			return body.length == 0 ? 0 : Math.max(1, body.length / 4);
		}
		catch (Exception e) {
			return 0;
		}
	}

	private String computeSnapshotHash(DashboardSnapshot snapshot) {
		try {
			byte[] input = objectMapper.writeValueAsBytes(snapshot);
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hash = digest.digest(input);
			StringBuilder sb = new StringBuilder(hash.length * 2);
			for (byte b : hash) {
				sb.append(String.format("%02x", b));
			}
			return sb.toString();
		}
		catch (Exception e) {
			return "sha256_error";
		}
	}
}
