package com.backend.dashboard.dashboard.service;

import com.backend.dashboard.dashboard.dto.DashboardOverviewResponse;
import com.backend.dashboard.dashboard.dto.SeriesBucket;
import com.backend.dashboard.dashboard.repository.DashboardRepository;
import com.backend.dashboard.dashboard.repository.DashboardRepository.CreatedAtBounds;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

	private static final ZoneId ZONE = DashboardService.ZONE;
	private static final String INSTANCIA = "Clicars";

	@Mock
	private DashboardRepository dashboardRepository;

	private DashboardService dashboardService;

	/** 2026-07-18T18:00:00-03:00 */
	private final Instant fixedNow = LocalDate.of(2026, 7, 18)
			.atTime(18, 0)
			.atZone(ZONE)
			.toInstant();

	@BeforeEach
	void setUp() {
		Clock clock = Clock.fixed(fixedNow, ZONE);
		dashboardService = new DashboardService(dashboardRepository, clock);
	}

	@Test
	void getOverview_aggregatesKpisAndFillsGaps() {
		when(dashboardRepository.countMessages(eq(INSTANCIA), any(), any()))
				.thenReturn(100L, 40L, 5L);
		when(dashboardRepository.countDistinctCustomers(eq(INSTANCIA), any(), any()))
				.thenReturn(20L, 8L, 2L);

		when(dashboardRepository.findDailySeries(eq(INSTANCIA), any(), any()))
				.thenReturn(List.of(
						SeriesBucket.builder().key("2026-07-18").messages(10).customers(3).build()
				));

		when(dashboardRepository.findHourlySeries(eq(INSTANCIA), any(), any()))
				.thenReturn(List.of(
						SeriesBucket.builder().key("18:00").messages(2).customers(1).build()
				));

		DashboardOverviewResponse overview = dashboardService.getOverview(INSTANCIA);

		assertThat(overview.getKpi().getTotalMessages30d()).isEqualTo(100L);
		assertThat(overview.getKpi().getTotalMessages7d()).isEqualTo(40L);
		assertThat(overview.getKpi().getTotalMessages24h()).isEqualTo(5L);
		assertThat(overview.getKpi().getUniqueCustomers30d()).isEqualTo(20L);
		assertThat(overview.getKpi().getUniqueCustomers7d()).isEqualTo(8L);
		assertThat(overview.getKpi().getUniqueCustomers24h()).isEqualTo(2L);

		assertThat(overview.getTimeSeries30d()).hasSize(30);
		assertThat(overview.getTimeSeries30d().getFirst().getDate()).isEqualTo("2026-06-19");
		assertThat(overview.getTimeSeries30d().getLast().getDate()).isEqualTo("2026-07-18");
		assertThat(overview.getTimeSeries30d().getLast().getMessages()).isEqualTo(10L);

		assertThat(overview.getTimeSeries7d()).hasSize(7);
		assertThat(overview.getTimeSeries7d().getFirst().getDate()).isEqualTo("2026-07-12");

		assertThat(overview.getTimeSeries24h()).hasSize(24);
		assertThat(overview.getTimeSeries24h().getLast().getHour()).isEqualTo("18:00");
		assertThat(overview.getTimeSeries24h().getLast().getMessages()).isEqualTo(2L);
		assertThat(overview.getTimeSeries24h().getFirst().getMessages()).isZero();
		assertThat(overview.isHistoricalFallback()).isFalse();
	}

	@Test
	void getOverview_fallsBackToHistoricalWhenRecentWindowEmpty() {
		when(dashboardRepository.countMessages(eq(INSTANCIA), any(), any()))
				.thenReturn(0L, 0L, 0L, 19L, 19L, 0L);
		when(dashboardRepository.countDistinctCustomers(eq(INSTANCIA), any(), any()))
				.thenReturn(0L, 0L, 0L, 5L, 5L, 0L);
		when(dashboardRepository.countMessagesAllTime(INSTANCIA)).thenReturn(1729L);
		when(dashboardRepository.countDistinctCustomersAllTime(INSTANCIA)).thenReturn(80L);

		Instant lastMsg = LocalDate.of(2026, 6, 16)
				.atTime(14, 55)
				.atZone(ZONE)
				.toInstant();
		when(dashboardRepository.findCreatedAtBounds(INSTANCIA))
				.thenReturn(Optional.of(new CreatedAtBounds(
						lastMsg.minus(1, ChronoUnit.DAYS),
						lastMsg
				)));

		when(dashboardRepository.findDailySeries(eq(INSTANCIA), any(), any()))
				.thenReturn(List.of(
						SeriesBucket.builder().key("2026-06-16").messages(10).customers(3).build()
				));
		when(dashboardRepository.findHourlySeries(eq(INSTANCIA), any(), any()))
				.thenReturn(List.of());

		DashboardOverviewResponse overview = dashboardService.getOverview(INSTANCIA);

		assertThat(overview.isHistoricalFallback()).isTrue();
		assertThat(overview.getKpi().getTotalMessages30d()).isEqualTo(1729L);
		assertThat(overview.getKpi().getUniqueCustomers30d()).isEqualTo(80L);
		assertThat(overview.getKpi().getTotalMessages7d()).isEqualTo(19L);
		assertThat(overview.getTimeSeries30d().getLast().getDate()).isEqualTo("2026-06-16");
		assertThat(overview.getTimeSeries30d().getLast().getMessages()).isEqualTo(10L);
	}

	@Test
	void fillDailyGaps_returnsZeroForMissingDays() {
		List<SeriesBucket> buckets = List.of(
				SeriesBucket.builder().key("2026-07-18").messages(5).customers(2).build()
		);

		var filled = dashboardService.fillDailyGaps(
				buckets,
				LocalDate.of(2026, 7, 16),
				LocalDate.of(2026, 7, 18)
		);

		assertThat(filled).hasSize(3);
		assertThat(filled.get(0).getDate()).isEqualTo("2026-07-16");
		assertThat(filled.get(0).getMessages()).isZero();
		assertThat(filled.get(2).getMessages()).isEqualTo(5L);
	}
}
