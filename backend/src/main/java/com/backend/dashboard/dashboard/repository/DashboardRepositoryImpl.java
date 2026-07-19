package com.backend.dashboard.dashboard.repository;

import com.backend.dashboard.dashboard.dto.SeriesBucket;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Consultas read-only em {@code historico_mensagens} (database {@code postgres}).
 * Agregações diárias/horárias usam timezone {@code America/Sao_Paulo} (UTC-3).
 */
@Repository
public class DashboardRepositoryImpl implements DashboardRepository {

	private static final String ZONE = "America/Sao_Paulo";

	private final JdbcTemplate jdbcTemplate;

	public DashboardRepositoryImpl(@Qualifier("postgresJdbcTemplate") JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public long countMessages(String instanceName, Instant fromInclusive, Instant toExclusive) {
		Long count = jdbcTemplate.queryForObject(
				"""
						SELECT COUNT(*)
						FROM historico_mensagens
						WHERE instance_name = ?
						  AND created_at >= ?
						  AND created_at < ?
						""",
				Long.class,
				instanceName,
				Timestamp.from(fromInclusive),
				Timestamp.from(toExclusive)
		);
		return count != null ? count : 0L;
	}

	@Override
	public long countDistinctCustomers(String instanceName, Instant fromInclusive, Instant toExclusive) {
		Long count = jdbcTemplate.queryForObject(
				"""
						SELECT COUNT(DISTINCT numero_cliente)
						FROM historico_mensagens
						WHERE instance_name = ?
						  AND created_at >= ?
						  AND created_at < ?
						""",
				Long.class,
				instanceName,
				Timestamp.from(fromInclusive),
				Timestamp.from(toExclusive)
		);
		return count != null ? count : 0L;
	}

	@Override
	public long countMessagesAllTime(String instanceName) {
		Long count = jdbcTemplate.queryForObject(
				"""
						SELECT COUNT(*)
						FROM historico_mensagens
						WHERE instance_name = ?
						""",
				Long.class,
				instanceName
		);
		return count != null ? count : 0L;
	}

	@Override
	public long countDistinctCustomersAllTime(String instanceName) {
		Long count = jdbcTemplate.queryForObject(
				"""
						SELECT COUNT(DISTINCT numero_cliente)
						FROM historico_mensagens
						WHERE instance_name = ?
						""",
				Long.class,
				instanceName
		);
		return count != null ? count : 0L;
	}

	@Override
	public Optional<CreatedAtBounds> findCreatedAtBounds(String instanceName) {
		return jdbcTemplate.query(
				"""
						SELECT MIN(created_at) AS min_at, MAX(created_at) AS max_at
						FROM historico_mensagens
						WHERE instance_name = ?
						  AND created_at IS NOT NULL
						""",
				rs -> {
					if (!rs.next()) {
						return Optional.empty();
					}
					Timestamp min = rs.getTimestamp("min_at");
					Timestamp max = rs.getTimestamp("max_at");
					if (min == null || max == null) {
						return Optional.empty();
					}
					return Optional.of(new CreatedAtBounds(min.toInstant(), max.toInstant()));
				},
				instanceName
		);
	}

	@Override
	public List<SeriesBucket> findDailySeries(String instanceName, Instant fromInclusive, Instant toExclusive) {
		return jdbcTemplate.query(
				"""
						SELECT to_char(CAST((created_at AT TIME ZONE ?) AS date), 'YYYY-MM-DD') AS bucket,
						       COUNT(*) AS messages,
						       COUNT(DISTINCT numero_cliente) AS customers
						FROM historico_mensagens
						WHERE instance_name = ?
						  AND created_at >= ?
						  AND created_at < ?
						GROUP BY 1
						ORDER BY 1
						""",
				(rs, rowNum) -> SeriesBucket.builder()
						.key(rs.getString("bucket"))
						.messages(rs.getLong("messages"))
						.customers(rs.getLong("customers"))
						.build(),
				ZONE,
				instanceName,
				Timestamp.from(fromInclusive),
				Timestamp.from(toExclusive)
		);
	}

	@Override
	public List<SeriesBucket> findHourlySeries(String instanceName, Instant fromInclusive, Instant toExclusive) {
		return jdbcTemplate.query(
				"""
						SELECT to_char(date_trunc('hour', created_at AT TIME ZONE ?), 'HH24:00') AS bucket,
						       COUNT(*) AS messages,
						       COUNT(DISTINCT numero_cliente) AS customers
						FROM historico_mensagens
						WHERE instance_name = ?
						  AND created_at >= ?
						  AND created_at < ?
						GROUP BY 1
						ORDER BY 1
						""",
				(rs, rowNum) -> SeriesBucket.builder()
						.key(rs.getString("bucket"))
						.messages(rs.getLong("messages"))
						.customers(rs.getLong("customers"))
						.build(),
				ZONE,
				instanceName,
				Timestamp.from(fromInclusive),
				Timestamp.from(toExclusive)
		);
	}
}
