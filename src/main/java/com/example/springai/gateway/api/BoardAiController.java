package com.example.springai.gateway.api;

import com.example.springai.gateway.api.dto.BoardExplainResult;
import com.example.springai.gateway.api.dto.DashboardSnapshot;
import com.example.springai.gateway.infra.GatewayRequestAttributes;
import com.example.springai.gateway.service.BoardExplainService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
public class BoardAiController {

	private final BoardExplainService boardExplainService;

	public BoardAiController(BoardExplainService boardExplainService) {
		this.boardExplainService = boardExplainService;
	}

	/**
	 * 同步解读接口（必选）。
	 */
	@PostMapping("/ai/board/explain")
	public BoardExplainResult explain(@Valid @RequestBody DashboardSnapshot snapshot, HttpServletRequest request) {
		request.setAttribute(GatewayRequestAttributes.BOARD_ID, snapshot.boardId());
		return boardExplainService.explain(snapshot, request);
	}

	/**
	 * SSE 流式接口（可选）：此实现以 SSE 方式返回一次性 JSON（占位），避免引入 WebFlux。
	 */
	@PostMapping(path = "/ai/board/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	public SseEmitter stream(@Valid @RequestBody DashboardSnapshot snapshot, HttpServletRequest request) {
		request.setAttribute(GatewayRequestAttributes.BOARD_ID, snapshot.boardId());

		SseEmitter emitter = new SseEmitter(30_000L);
		new Thread(() -> {
			try {
				BoardExplainResult result = boardExplainService.explain(snapshot, request);
				emitter.send(SseEmitter.event().name("board-explain").data(result));
				emitter.complete();
			}
			catch (Exception e) {
				emitter.completeWithError(e);
			}
		}, "board-ai-sse").start();

		return emitter;
	}
}
