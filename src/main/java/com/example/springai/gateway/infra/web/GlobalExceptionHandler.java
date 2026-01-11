package com.example.springai.gateway.infra.web;

import com.example.springai.gateway.infra.GatewayRequestAttributes;
import com.example.springai.gateway.service.InvalidModelOutputException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
		request.setAttribute(GatewayRequestAttributes.ERROR_TYPE, "BAD_REQUEST");
		return ResponseEntity.status(HttpStatus.BAD_REQUEST)
				.body(new ErrorResponse(new ErrorBody("BAD_REQUEST", "validation failed", requestId(request))));
	}

	@ExceptionHandler(InvalidModelOutputException.class)
	public ResponseEntity<ErrorResponse> handleModelOutputInvalid(InvalidModelOutputException ex, HttpServletRequest request) {
		request.setAttribute(GatewayRequestAttributes.ERROR_TYPE, "MODEL_OUTPUT_INVALID");
		return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
				.body(new ErrorResponse(new ErrorBody("MODEL_OUTPUT_INVALID", ex.reason(), requestId(request))));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleAny(Exception ex, HttpServletRequest request) {
		request.setAttribute(GatewayRequestAttributes.ERROR_TYPE, "INTERNAL_ERROR");
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(new ErrorResponse(new ErrorBody("INTERNAL_ERROR", "unexpected error", requestId(request))));
	}

	private static String requestId(HttpServletRequest request) {
		Object v = request.getAttribute(GatewayRequestAttributes.REQUEST_ID);
		return v == null ? "" : String.valueOf(v);
	}

	public record ErrorResponse(ErrorBody error) {
	}

	public record ErrorBody(String code, String message, String requestId) {
	}
}
