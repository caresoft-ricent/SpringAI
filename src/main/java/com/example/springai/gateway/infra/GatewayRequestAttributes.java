package com.example.springai.gateway.infra;

public final class GatewayRequestAttributes {
	private GatewayRequestAttributes() {
	}

	public static final String PRINCIPAL = "GATEWAY_PRINCIPAL";
	public static final String REQUEST_ID = "GATEWAY_REQUEST_ID";
	public static final String REQUEST_START_NANOS = "GATEWAY_REQUEST_START_NANOS";
	public static final String BOARD_ID = "GATEWAY_BOARD_ID";
	public static final String SNAPSHOT_HASH = "GATEWAY_SNAPSHOT_HASH";
	public static final String MODEL = "GATEWAY_MODEL";
	public static final String LATENCY_MS = "GATEWAY_LATENCY_MS";
	public static final String ERROR_TYPE = "GATEWAY_ERROR_TYPE";
}
