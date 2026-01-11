package com.example.springai.gateway.infra.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "gateway.ratelimit")
public class GatewayRateLimitProperties {

	private boolean enabled = true;

	/**
	 * 每 tenantId+userId 每分钟允许的请求数。
	 */
	private int perUserPerMinute = 60;

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public int getPerUserPerMinute() {
		return perUserPerMinute;
	}

	public void setPerUserPerMinute(int perUserPerMinute) {
		this.perUserPerMinute = perUserPerMinute;
	}
}
