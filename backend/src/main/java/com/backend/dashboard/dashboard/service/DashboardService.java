package com.backend.dashboard.dashboard.service;

import com.backend.dashboard.dashboard.dto.DashboardOverviewResponse;
import com.backend.dashboard.dashboard.dto.DashboardOverviewResponse.DailySeriesPoint;
import com.backend.dashboard.dashboard.dto.DashboardOverviewResponse.HourlySeriesPoint;
import com.backend.dashboard.dashboard.dto.DashboardOverviewResponse.KpiMetrics;
import com.backend.dashboard.dashboard.dto.SeriesBucket;
import com.backend.dashboard.dashboard.repository.DashboardRepository;
import com.backend.dashboard.dashboard.repository.DashboardRepository.CreatedAtBounds;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardService {

	/** Timezone das séries temporais e janelas de calendário (UTC-3). */
	public static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

	private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;
	private static final DateTimeFormatter HOUR_FORMAT = DateTimeFormatter.ofPattern("HH:00");

	private final DashboardRepository dashboardRepository;
	private final Clock clock;

	@Transactional(readOnly = true)
	public DashboardOverviewResponse getOverview(String instancia) {
		Instant now = clock.instant();
		DashboardOverviewResponse recent = buildOverview(instancia, now, false);

		if (recent.getKpi().getTotalMessages30d() > 0) {
			return recent;
		}

		long allMessages = dashboardRepository.countMessagesAllTime(instancia);
		if (allMessages == 0) {
			return recent;
		}

		Optional<CreatedAtBounds> bounds = dashboardRepository.findCreatedAtBounds(instancia);
		// +1ms: repositório usa created_at < toExclusive; sem isso a última mensagem some.
		Instant reference = bounds
				.map(CreatedAtBounds::max)
				.map(max -> max.plusMillis(1))
				.orElse(now);

		log.info(
				"Dashboard fallback histórico instancia={} | allMessages={} | reference={}",
				instancia, allMessages, reference
		);

		DashboardOverviewResponse fallback = buildOverview(instancia, reference, true);
		fallback.getKpi().setTotalMessages30d(allMessages);
		fallback.getKpi().setUniqueCustomers30d(
				dashboardRepository.countDistinctCustomersAllTime(instancia)
		);
		return fallback;
	}

	private DashboardOverviewResponse buildOverview(
			String instancia,
			Instant reference,
			boolean historicalFallback
	) {
		Instant from30d = reference.minus(30, ChronoUnit.DAYS);
		Instant from7d = reference.minus(7, ChronoUnit.DAYS);
		Instant from24h = reference.minus(24, ChronoUnit.HOURS);

		long messages30d = dashboardRepository.countMessages(instancia, from30d, reference);
		long messages7d = dashboardRepository.countMessages(instancia, from7d, reference);
		long messages24h = dashboardRepository.countMessages(instancia, from24h, reference);

		long customers30d = dashboardRepository.countDistinctCustomers(instancia, from30d, reference);
		long customers7d = dashboardRepository.countDistinctCustomers(instancia, from7d, reference);
		long customers24h = dashboardRepository.countDistinctCustomers(instancia, from24h, reference);

		log.info(
				"Dashboard overview instancia={} fallback={} | msgs30d={} msgs7d={} msgs24h={} | cust30d={} cust7d={} cust24h={}",
				instancia, historicalFallback,
				messages30d, messages7d, messages24h, customers30d, customers7d, customers24h
		);

		LocalDate today = LocalDate.ofInstant(reference, ZONE);

		List<DailySeriesPoint> series30d = fillDailyGaps(
				dashboardRepository.findDailySeries(instancia, startOfDay(today.minusDays(29)), reference),
				today.minusDays(29),
				today
		);

		List<DailySeriesPoint> series7d = fillDailyGaps(
				dashboardRepository.findDailySeries(instancia, startOfDay(today.minusDays(6)), reference),
				today.minusDays(6),
				today
		);

		List<HourlySeriesPoint> series24h = fillHourlyGaps(
				dashboardRepository.findHourlySeries(instancia, from24h, reference),
				reference
		);

		return DashboardOverviewResponse.builder()
				.historicalFallback(historicalFallback)
				.kpi(KpiMetrics.builder()
						.totalMessages30d(messages30d)
						.totalMessages7d(messages7d)
						.totalMessages24h(messages24h)
						.uniqueCustomers30d(customers30d)
						.uniqueCustomers7d(customers7d)
						.uniqueCustomers24h(customers24h)
						.build())
				.timeSeries30d(series30d)
				.timeSeries7d(series7d)
				.timeSeries24h(series24h)
				.build();
	}

	private Instant startOfDay(LocalDate day) {
		return day.atStartOfDay(ZONE).toInstant();
	}

	List<DailySeriesPoint> fillDailyGaps(List<SeriesBucket> buckets, LocalDate from, LocalDate toInclusive) {
		Map<String, SeriesBucket> byDay = buckets.stream()
				.collect(Collectors.toMap(SeriesBucket::getKey, b -> b, (a, b) -> a));

		List<DailySeriesPoint> result = new ArrayList<>();
		for (LocalDate day = from; !day.isAfter(toInclusive); day = day.plusDays(1)) {
			String key = DAY_FORMAT.format(day);
			SeriesBucket bucket = byDay.get(key);
			result.add(DailySeriesPoint.builder()
					.date(key)
					.messages(bucket != null ? bucket.getMessages() : 0L)
					.customers(bucket != null ? bucket.getCustomers() : 0L)
					.build());
		}
		return result;
	}

	List<HourlySeriesPoint> fillHourlyGaps(List<SeriesBucket> buckets, Instant now) {
		Map<String, SeriesBucket> byHour = buckets.stream()
				.collect(Collectors.toMap(SeriesBucket::getKey, b -> b, (a, b) -> a));

		LocalDateTime endHour = LocalDateTime.ofInstant(now, ZONE).truncatedTo(ChronoUnit.HOURS);
		LocalDateTime startHour = endHour.minusHours(23);

		List<HourlySeriesPoint> result = new ArrayList<>();
		for (LocalDateTime hour = startHour; !hour.isAfter(endHour); hour = hour.plusHours(1)) {
			String key = HOUR_FORMAT.format(hour);
			SeriesBucket bucket = byHour.get(key);
			result.add(HourlySeriesPoint.builder()
					.hour(key)
					.messages(bucket != null ? bucket.getMessages() : 0L)
					.customers(bucket != null ? bucket.getCustomers() : 0L)
					.build());
		}
		return result;
	}
}
