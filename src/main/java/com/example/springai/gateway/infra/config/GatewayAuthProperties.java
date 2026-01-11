package com.example.springai.gateway.infra.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "gateway.auth")
public class GatewayAuthProperties {

	/**
	 * 是否启用鉴权与身份解析。
	 */
	private boolean enabled = true;

	/**
	 * dev: 允许使用调试头模拟登录；prod: 解析 JWT（可选校验，默认仅解析）。
	 */
	private Mode mode = Mode.DEV;

	private final Dev dev = new Dev();
	private final Prod prod = new Prod();

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public Mode getMode() {
		return mode;
	}

	public void setMode(Mode mode) {
		this.mode = mode;
	}

	public Dev getDev() {
		return dev;
	}

	public Prod getProd() {
		return prod;
	}

	public enum Mode {
		DEV,
		PROD
	}

	public static class Dev {
		private String defaultTenantId = "tenant-demo";
		private String defaultUserId = "user-demo";

		public String getDefaultTenantId() {
			return defaultTenantId;
		}

		public void setDefaultTenantId(String defaultTenantId) {
			this.defaultTenantId = defaultTenantId;
		}

		public String getDefaultUserId() {
			return defaultUserId;
		}

		public void setDefaultUserId(String defaultUserId) {
			this.defaultUserId = defaultUserId;
		}
	}

	public static class Prod {
		private String userClaim = "sub";
		private String tenantClaim = "tenantId";

		/**
		 * 若为 true，则必须提供 Bearer JWT，否则 401。
		 */
		private boolean requireJwt = true;

		public String getUserClaim() {
			return userClaim;
		}

		public void setUserClaim(String userClaim) {
			this.userClaim = userClaim;
		}

		public String getTenantClaim() {
			return tenantClaim;
		}

		public void setTenantClaim(String tenantClaim) {
			this.tenantClaim = tenantClaim;
		}

		public boolean isRequireJwt() {
			return requireJwt;
		}

		public void setRequireJwt(boolean requireJwt) {
			this.requireJwt = requireJwt;
		}
	}
}
