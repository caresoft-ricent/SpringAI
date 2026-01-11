package com.example.springai.gateway.service.prompts;

import com.example.springai.gateway.api.dto.DashboardSnapshot;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

@Component
public class Prompts {

	private final ObjectMapper objectMapper;

	public Prompts(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	public String boardExplain(DashboardSnapshot snapshot, PromptTheme theme) {
		String snapshotJson;
		try {
			snapshotJson = objectMapper.writeValueAsString(snapshot);
		}
		catch (JsonProcessingException e) {
			throw new IllegalArgumentException("failed to serialize snapshot", e);
		}

		String themeBlock = switch (theme) {
			case QUALITY -> """
主题：QUALITY（高质量经营解读）
- 目标：给管理者可执行、可追踪的结论；优先量化、对比、排序。
- 风格：简洁、明确；每条风险都要给证据（引用 snapshot 中已有字段）。
""";
			case SAFETY -> """
主题：SAFETY（保守与合规优先）
- 目标：避免臆测与误导；不确定必须说明“不足以判断”。
- 风格：保守；多给“需要补充哪些数据”与“如何验证”。
""";
			case PROGRESS -> """
主题：PROGRESS（进展/复盘导向）
- 目标：面向周/月复盘；强调趋势、进展、偏离、下一步责任与截止提示。
- 风格：结构化；尽量把 next_actions 写成可落地的任务。
""";
		};

		return """
你是资深数据分析师与经营解读助手。

【硬性规则】
1) 只基于我提供的 DashboardSnapshot JSON；不得编造 snapshot 中不存在的数据或结论。
2) 如果信息不足以支持判断，必须明确写“不足以判断”，并给出需要补充的数据建议（放在 hypotheses/howToVerify 或 next_actions 里）。
3) 输出必须是严格 JSON，且只能输出 JSON：
	 - 禁止夹带任何多余文本、解释、Markdown、代码块。
	 - 禁止增加 schema 之外的字段。
4) 证据引用优先级：
	 - risks.evidence 必须优先引用 snapshot.kpis / snapshot.breakdowns / snapshot.trends 中已有字段。
	 - evidence.value 必须来自 snapshot（可以是 kpi.value、change、bucket.value、point.value、filters 中的值等）。
5) 指标口径说明：
	 - 如果 snapshot.metricDefsVersion 非空，必须在 meta.metricDefsVersion 原样回显。

【输出 JSON Schema（必须严格遵守）】
{
	"summary": string,
	"risks": [
		{
			"title": string,
			"reason": string,
			"evidence": [
				{"metricId": string, "dimension": string, "key": string, "value": any}
			]
		}
	],
	"hypotheses": [
		{"text": string, "howToVerify": string}
	],
	"next_actions": [
		{"action": string, "ownerHint": string|null, "deadlineHint": string|null, "jump": string|null}
	],
	"meta": {
		"model": string,
		"latencyMs": number,
		"snapshotHash": string,
		"metricDefsVersion": string|null
	}
}

""" + themeBlock + """

【输入 DashboardSnapshot JSON】
""" + snapshotJson;
	}

}
