package com.example.springai.gateway.infra.ratelimit;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.example.springai.gateway.infra.config.GatewayRateLimitProperties;
import org.springframework.stereotype.Component;

@Component
public class InMemoryFixedWindowRateLimiter implements RateLimiter {

	private final GatewayRateLimitProperties props;
	private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

	public InMemoryFixedWindowRateLimiter(GatewayRateLimitProperties props) {
		this.props = props;
	}

	@Override
	public boolean allow(String tenantId, String userId) {
		int limit = props.getPerUserPerMinute();
		if (!props.isEnabled() || limit <= 0) {
			return true;
		}

		String key = (tenantId == null ? "" : tenantId) + ":" + (userId == null ? "" : userId);
		long window = Instant.now().getEpochSecond() / 60;

		WindowCounter counter = counters.compute(key, (k, old) -> {
			if (old == null || old.window != window) {
				return new WindowCounter(window, 1);
			}
			return new WindowCounter(old.window, old.count + 1);
		});

		return counter.count <= limit;
	}

	private record WindowCounter(long window, int count) {
	}
}
