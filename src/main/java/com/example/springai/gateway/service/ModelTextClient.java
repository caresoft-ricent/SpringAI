package com.example.springai.gateway.service;

/**
 * A tiny abstraction over the LLM call so we can unit-test strict JSON parsing/validation
 * without pulling up a Spring context.
 */
public interface ModelTextClient {
	ModelTextResponse generate(String systemPrompt, String userPrompt);

	record ModelTextResponse(String content, String model, long latencyMs) {
	}
}
