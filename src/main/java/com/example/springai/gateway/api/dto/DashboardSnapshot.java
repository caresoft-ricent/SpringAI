package com.example.springai.gateway.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/**
 * DashboardSnapshot 是前端已经渲染/聚合后的数据快照。
 * Gateway 不连接数据库、不二次取数，仅基于该快照做解读。
 */
public record DashboardSnapshot(
		@NotBlank String boardId,
		@NotNull Instant generatedAt,
		@NotBlank String metricDefsVersion,
		Map<String, Object> filters,
		@NotEmpty List<Kpi> kpis,
		List<Trend> trends,
		List<Breakdown> breakdowns,
		Map<String, Object> extra
) {
	/**
	 * KPI：单值指标（可选带同比/环比、口径、解释等）。
	 */
	public record Kpi(
			@NotBlank String metricId,
			String name,
			@NotNull Object value,
			String unit,
			Change change,
			String note,
			Map<String, Object> extra
	) {
	}

	/**
	 * 趋势：时间序列。
	 */
	public record Trend(
			@NotBlank String metricId,
			String name,
			@NotEmpty List<Point> points,
			String unit,
			Map<String, Object> extra
	) {
		public record Point(
				@NotBlank String ts,
				@NotNull Object value
		) {
		}
	}

	/**
	 * 拆解：按维度分组的 TopN/分布。
	 */
	public record Breakdown(
			@NotBlank String metricId,
			@NotBlank String dimension,
			@NotEmpty List<Bucket> buckets,
			String unit,
			Map<String, Object> extra
	) {
		public record Bucket(
				@NotBlank String key,
				@NotNull Object value,
				Map<String, Object> extra
		) {
		}
	}

	public record Change(
			String type,
			Object value,
			String unit,
			String referenceLabel
	) {
	}
}
