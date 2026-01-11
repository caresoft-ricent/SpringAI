package com.example.springai.gateway.service;

public class InvalidModelOutputException extends RuntimeException {

	private final String reason;

	public InvalidModelOutputException(String reason) {
		super(reason);
		this.reason = reason;
	}

	public InvalidModelOutputException(String reason, Throwable cause) {
		super(reason, cause);
		this.reason = reason;
	}

	public String reason() {
		return reason;
	}
}
