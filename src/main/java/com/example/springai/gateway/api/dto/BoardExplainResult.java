package com.example.springai.gateway.api.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 固定结构输出：看板 AI 解读结果。
 *
 * 约束：Gateway 必须输出该结构 JSON；并对模型返回进行 JSON 解析 + 校验，不合格则触发一次“修复重试”。
 */
public record BoardExplainResult(
		@NotBlank String summary,
		@NotNull List<Risk> risks,
		@NotNull List<Hypothesis> hypotheses,
		@JsonProperty("next_actions") @NotNull List<NextAction> nextActions,
		@NotNull Meta meta
) {
	public record Risk(
			@NotBlank String title,
			@NotBlank String reason,
			@NotEmpty List<Evidence> evidence
	) {
		public record Evidence(
				@NotBlank String metricId,
				@NotBlank String dimension,
				@NotBlank String key,
				@NotNull Object value
		) {
		}
	}

	public record Hypothesis(
			@NotBlank String text,
			@NotBlank String howToVerify
	) {
	}

	public record NextAction(
			@NotBlank String action,
			String ownerHint,
			String deadlineHint,
			String jump
	) {
	}

	public record Meta(
			@NotBlank String model,
			long latencyMs,
			@NotBlank String snapshotHash,
			String metricDefsVersion
	) {
	}
}
