package com.example.springai.gateway.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class SpringAiModelTextClient implements ModelTextClient {

	private final ChatClient chatClient;

	@Value("${spring.ai.ollama.chat.options.model:unknown}")
	private String modelName;

	public SpringAiModelTextClient(ChatClient.Builder chatClientBuilder) {
		this.chatClient = chatClientBuilder.build();
	}

	@Override
	public ModelTextResponse generate(String systemPrompt, String userPrompt) {
		long start = System.nanoTime();
		String content = this.chatClient.prompt()
				.system(systemPrompt)
				.user(userPrompt)
				.call()
				.content();
		long latencyMs = (System.nanoTime() - start) / 1_000_000;
		String model = (modelName == null || modelName.isBlank()) ? "ollama" : modelName;
		return new ModelTextResponse(content == null ? "" : content, model, latencyMs);
	}
}
