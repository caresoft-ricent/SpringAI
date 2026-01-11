package com.example.springai.gateway.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.example.springai.gateway.api.dto.BoardExplainResult;
import com.example.springai.gateway.api.dto.DashboardSnapshot;
import com.example.springai.gateway.infra.auth.RequestPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import com.example.springai.gateway.service.prompts.PromptTheme;
import com.example.springai.gateway.service.prompts.Prompts;

/**
 * 真实大模型解读器：使用 Spring AI ChatClient。
 *
 * 说明：仍然遵守边界：不连接 DB，不二次取数，只基于 DashboardSnapshot。
 */
@Component
public class SpringAiBoardExplainer implements BoardExplainer {

	private final ModelTextClient modelTextClient;
	private final ObjectMapper objectMapper;
	private final Validator validator;
	private final Prompts prompts;
	private final String aiMode;

	public SpringAiBoardExplainer(
			ModelTextClient modelTextClient,
			ObjectMapper objectMapper,
			Validator validator,
			Prompts prompts,
			@Value("${gateway.ai.mode:mock}") String aiMode
	) {
		this.modelTextClient = modelTextClient;
		this.objectMapper = objectMapper;
		this.validator = validator;
		this.prompts = prompts;
		this.aiMode = aiMode;
	}

	@Override
	public BoardExplainResult explain(DashboardSnapshot snapshot, RequestPrincipal principal, ExplainContext context) {
		if (!"ollama".equalsIgnoreCase(aiMode)) {
			throw new IllegalStateException("SpringAiBoardExplainer is active only when gateway.ai.mode=ollama");
		}

		String systemPrompt = "你是一个只输出 JSON 的看板解读引擎。";
		String userPrompt = prompts.boardExplain(snapshot, PromptTheme.QUALITY);

		ModelTextClient.ModelTextResponse first = modelTextClient.generate(systemPrompt, userPrompt);
		ParseAttempt parsed = parseAndValidate(first.content());
		ModelTextClient.ModelTextResponse used = first;

		if (!parsed.ok()) {
			String repairUser = buildRepairPrompt(snapshot, parsed.errorMessage(), first.content());
			ModelTextClient.ModelTextResponse second = modelTextClient.generate(systemPrompt, repairUser);
			ParseAttempt parsed2 = parseAndValidate(second.content());
			if (!parsed2.ok()) {
				throw new InvalidModelOutputException("model output invalid after repair retry: " + parsed2.errorMessage());
			}
			parsed = parsed2;
			used = second;
		}

		BoardExplainResult llm = parsed.result();
		BoardExplainResult.Meta meta = new BoardExplainResult.Meta(
				used.model() == null || used.model().isBlank() ? "ollama" : used.model(),
				Math.max(0, used.latencyMs()),
				context.snapshotHash(),
				snapshot.metricDefsVersion()
		);

		return new BoardExplainResult(
				llm.summary(),
				llm.risks(),
				llm.hypotheses(),
				llm.nextActions(),
				meta
		);
	}

	private String buildRepairPrompt(DashboardSnapshot snapshot, String errors, String previousOutput) {
		String trimmedPrev = previousOutput == null ? "" : previousOutput;
		if (trimmedPrev.length() > 4000) {
			trimmedPrev = trimmedPrev.substring(0, 4000);
		}

		String snapshotJson;
		try {
			snapshotJson = objectMapper.writeValueAsString(snapshot);
		}
		catch (Exception e) {
			throw new IllegalArgumentException("failed to serialize snapshot", e);
		}

		return """
上一次输出不合格，请修复并重新输出。

错误原因（解析/校验）：
""" + errors + """

硬性要求：
- 只输出 JSON（不要 Markdown、不要解释文字、不要代码块）。
- 严格匹配 schema（字段必须齐全，不得增加字段）。
- next_actions 必须是下划线命名。

上一次输出（供你修复参考）：
""" + trimmedPrev + """

DashboardSnapshot JSON：
""" + snapshotJson;
	}

	private ParseAttempt parseAndValidate(String modelText) {
		String candidate = sanitizeToJson(modelText);
		BoardExplainResult result;
		try {
			result = objectMapper.readValue(candidate, BoardExplainResult.class);
		}
		catch (Exception e) {
			return ParseAttempt.error("invalid json: " + e.getMessage());
		}

		Set<ConstraintViolation<BoardExplainResult>> violations = validator.validate(result);
		if (!violations.isEmpty()) {
			List<String> parts = new ArrayList<>();
			for (ConstraintViolation<BoardExplainResult> v : violations) {
				parts.add(v.getPropertyPath() + ": " + v.getMessage());
			}
			return ParseAttempt.error("validation failed: " + String.join("; ", parts));
		}

		return ParseAttempt.ok(result);
	}

	private static String sanitizeToJson(String text) {
		if (text == null) {
			return "";
		}
		String t = text.trim();
		if (t.startsWith("```")) {
			int firstNewline = t.indexOf('\n');
			if (firstNewline > 0) {
				t = t.substring(firstNewline + 1);
			}
			int fence = t.lastIndexOf("```");
			if (fence >= 0) {
				t = t.substring(0, fence);
			}
			t = t.trim();
		}
		int start = t.indexOf('{');
		int end = t.lastIndexOf('}');
		if (start >= 0 && end > start) {
			return t.substring(start, end + 1);
		}
		return t;
	}

	private record ParseAttempt(boolean ok, BoardExplainResult result, String errorMessage) {
		static ParseAttempt ok(BoardExplainResult result) {
			return new ParseAttempt(true, result, "");
		}

		static ParseAttempt error(String error) {
			return new ParseAttempt(false, null, error == null ? "" : error);
		}
	}
}
