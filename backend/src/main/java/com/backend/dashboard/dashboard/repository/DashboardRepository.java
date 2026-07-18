package com.backend.dashboard.dashboard.repository;

import com.backend.dashboard.dashboard.dto.SeriesBucket;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface DashboardRepository {

	long countMessages(String instanceName, Instant fromInclusive, Instant toExclusive);

	long countDistinctCustomers(String instanceName, Instant fromInclusive, Instant toExclusive);

	/** Contagem total da instância (inclui {@code created_at} NULL). */
	long countMessagesAllTime(String instanceName);

	/** Clientes distintos totais da instância (inclui {@code created_at} NULL). */
	long countDistinctCustomersAllTime(String instanceName);

	/**
	 * Menor e maior {@code created_at} não-nulos da instância.
	 * Vazio se não houver linhas com data.
	 */
	Optional<CreatedAtBounds> findCreatedAtBounds(String instanceName);

	List<SeriesBucket> findDailySeries(String instanceName, Instant fromInclusive, Instant toExclusive);

	List<SeriesBucket> findHourlySeries(String instanceName, Instant fromInclusive, Instant toExclusive);

	record CreatedAtBounds(Instant min, Instant max) {
	}
}
