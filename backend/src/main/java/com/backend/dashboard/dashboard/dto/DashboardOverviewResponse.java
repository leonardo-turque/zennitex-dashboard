package com.backend.dashboard.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardOverviewResponse {

	private KpiMetrics kpi;
	private List<DailySeriesPoint> timeSeries30d;
	private List<DailySeriesPoint> timeSeries7d;
	private List<HourlySeriesPoint> timeSeries24h;

	/**
	 * {@code true} quando a janela recente (30d a partir de agora) está vazia
	 * e a resposta usa o histórico disponível da instância (âncora no último {@code created_at}).
	 */
	@Builder.Default
	private boolean historicalFallback = false;

	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class KpiMetrics {
		private long totalMessages30d;
		private long totalMessages7d;
		private long totalMessages24h;
		private long uniqueCustomers30d;
		private long uniqueCustomers7d;
		private long uniqueCustomers24h;
	}

	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class DailySeriesPoint {
		private String date;
		private long messages;
		private long customers;
	}

	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class HourlySeriesPoint {
		private String hour;
		private long messages;
		private long customers;
	}
}
