package com.example.springai.gateway.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;

import com.example.springai.gateway.api.dto.BoardExplainResult;
import com.example.springai.gateway.api.dto.DashboardSnapshot;
import com.example.springai.gateway.infra.auth.RequestPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

class StructuredOutputEnforcementTests {

	@Test
	void parsesAndValidatesModelJson() {
		ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
		Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

		SequencedModelTextClient model = new SequencedModelTextClient(List.of(
				new ModelTextClient.ModelTextResponse(validJson(), "test-model", 123)
		));

		SpringAiBoardExplainer explainer = new SpringAiBoardExplainer(
				model,
				objectMapper,
				validator,
				new com.example.springai.gateway.service.prompts.Prompts(objectMapper),
				"ollama"
		);

		DashboardSnapshot snapshot = fixedSnapshot();
		RequestPrincipal principal = new RequestPrincipal("tenant-demo", "user-demo", "t");
		BoardExplainer.ExplainContext ctx = new BoardExplainer.ExplainContext("req-1", "hash-abc", 100);

		BoardExplainResult result = explainer.explain(snapshot, principal, ctx);

		assertThat(model.calls).isEqualTo(1);
		assertThat(result.summary()).isEqualTo("总结OK");
		assertThat(result.risks()).hasSize(1);
		assertThat(result.hypotheses()).hasSize(1);
		assertThat(result.nextActions()).hasSize(1);
		assertThat(result.meta().model()).isEqualTo("test-model");
		assertThat(result.meta().latencyMs()).isEqualTo(123);
		assertThat(result.meta().snapshotHash()).isEqualTo("hash-abc");
		assertThat(result.meta().metricDefsVersion()).isEqualTo("v2026-01-01");
	}

	@Test
	void invalidJsonTriggersOneRepairRetry() {
		ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
		Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

		SequencedModelTextClient model = new SequencedModelTextClient(List.of(
				new ModelTextClient.ModelTextResponse("NOT_JSON", "test-model", 10),
				new ModelTextClient.ModelTextResponse(validJson(), "test-model", 20)
		));

		SpringAiBoardExplainer explainer = new SpringAiBoardExplainer(
				model,
				objectMapper,
				validator,
				new com.example.springai.gateway.service.prompts.Prompts(objectMapper),
				"ollama"
		);

		DashboardSnapshot snapshot = fixedSnapshot();
		RequestPrincipal principal = new RequestPrincipal("tenant-demo", "user-demo", "t");
		BoardExplainer.ExplainContext ctx = new BoardExplainer.ExplainContext("req-2", "hash-def", 100);

		BoardExplainResult result = explainer.explain(snapshot, principal, ctx);

		assertThat(model.calls).isEqualTo(2);
		assertThat(result.summary()).isEqualTo("总结OK");
		assertThat(result.meta().snapshotHash()).isEqualTo("hash-def");
		assertThat(result.meta().latencyMs()).isEqualTo(20);
		assertThat(result.meta().metricDefsVersion()).isEqualTo("v2026-01-01");
	}

	private static DashboardSnapshot fixedSnapshot() {
		return new DashboardSnapshot(
				"board_001",
				Instant.parse("2026-01-08T09:30:00Z"),
				"v2026-01-01",
				Map.of("region", "ALL", "channel", "ALL"),
				List.of(
						new DashboardSnapshot.Kpi("gmv", "GMV", 123.45, "CNY", null, null, null)
				),
				List.of(),
				List.of(),
				Map.of("notes", "test")
		);
	}

	private static String validJson() {
		return """
{
	\"summary\": \"总结OK\",
	\"risks\": [
		{
			\"title\": \"风险A\",
			\"reason\": \"原因A\",
			\"evidence\": [
				{\"metricId\": \"gmv\", \"dimension\": \"ALL\", \"key\": \"value\", \"value\": 123.45}
			]
		}
	],
	\"hypotheses\": [
		{\"text\": \"假设A\", \"howToVerify\": \"验证A\"}
	],
	\"next_actions\": [
		{\"action\": \"动作A\", \"ownerHint\": \"owner\", \"deadlineHint\": \"tomorrow\", \"jump\": \"/x\"}
	],
	\"meta\": {\"model\": \"ignored\", \"latencyMs\": 1, \"snapshotHash\": \"ignored\", \"metricDefsVersion\": \"v2026-01-01\"}
}
""";
	}

	private static final class SequencedModelTextClient implements ModelTextClient {
		private final Deque<ModelTextResponse> responses;
		private int calls;

		private SequencedModelTextClient(List<ModelTextResponse> responses) {
			this.responses = new ArrayDeque<>(responses);
		}

		@Override
		public ModelTextResponse generate(String systemPrompt, String userPrompt) {
			calls++;
			return responses.removeFirst();
		}
	}
}
