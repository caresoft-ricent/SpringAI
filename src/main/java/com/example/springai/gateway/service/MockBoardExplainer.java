package com.example.springai.gateway.service;

import java.util.ArrayList;
import java.util.List;

import com.example.springai.gateway.api.dto.BoardExplainResult;
import com.example.springai.gateway.api.dto.DashboardSnapshot;
import com.example.springai.gateway.infra.auth.RequestPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 本地可跑通的 Mock 解读器：不调用大模型。
 */
@Component
public class MockBoardExplainer implements BoardExplainer {

	@Value("${gateway.ai.mode:mock}")
	private String aiMode;

	@Override
	public BoardExplainResult explain(DashboardSnapshot snapshot, RequestPrincipal principal, ExplainContext context) {
		if (!"mock".equalsIgnoreCase(aiMode)) {
			throw new IllegalStateException("MockBoardExplainer is active only when gateway.ai.mode=mock");
		}

		String summary = "已接收快照（boardId=" + snapshot.boardId() + ", generatedAt=" + snapshot.generatedAt() +
				", metricDefsVersion=" + snapshot.metricDefsVersion() + "）。当前解读为 Mock 输出，用于本地联调与结构验证。";

		List<BoardExplainResult.Risk> risks = new ArrayList<>();
		List<BoardExplainResult.Hypothesis> hypotheses = new ArrayList<>();
		List<BoardExplainResult.NextAction> nextActions = new ArrayList<>();

		String exampleMetricId = snapshot.kpis().isEmpty() ? "unknown" : snapshot.kpis().get(0).metricId();
		risks.add(new BoardExplainResult.Risk(
				"口径/版本变更风险",
				"metricDefsVersion 或 filters 变化会影响解读稳定性，需要同步更新提示词与校验规则。",
				List.of(new BoardExplainResult.Risk.Evidence(exampleMetricId, "ALL", "metricDefsVersion", snapshot.metricDefsVersion()))
		));

		hypotheses.add(new BoardExplainResult.Hypothesis(
				"若核心 KPI 下降，可能与渠道结构或活动节奏变化有关",
				"对比 filters 中不同 channel/region 口径的 KPI，并查看 trends 是否出现拐点"
		));

		nextActions.add(new BoardExplainResult.NextAction(
				"补齐关键拆解维度",
				"owner:数据/分析",
				"本周内",
				"/dashboards/" + snapshot.boardId()
		));

		BoardExplainResult.Meta meta = new BoardExplainResult.Meta(
				"mock",
				0,
				context.snapshotHash(),
				snapshot.metricDefsVersion()
		);

		return new BoardExplainResult(summary, risks, hypotheses, nextActions, meta);
	}
}
