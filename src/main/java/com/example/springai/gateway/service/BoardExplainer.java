package com.example.springai.gateway.service;

import com.example.springai.gateway.api.dto.BoardExplainResult;
import com.example.springai.gateway.api.dto.DashboardSnapshot;
import com.example.springai.gateway.infra.auth.RequestPrincipal;

public interface BoardExplainer {
	BoardExplainResult explain(DashboardSnapshot snapshot, RequestPrincipal principal, ExplainContext context);

	record ExplainContext(String requestId, String snapshotHash, int inputTokensEstimated) {
	}
}
