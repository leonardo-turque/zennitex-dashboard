package com.backend.dashboard.bloqueio.repository;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

@Repository
public class BloqueioRepositoryImpl implements BloqueioRepository {

	private final JdbcTemplate jdbcTemplate;

	public BloqueioRepositoryImpl(@Qualifier("postgresJdbcTemplate") JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public List<Long> findTelefonesByInstancia(String instancia) {
		return jdbcTemplate.query(
				"""
						SELECT telefone
						FROM bloqueio_atendimento
						WHERE instancia = ?
						  AND telefone IS NOT NULL
						ORDER BY id DESC
						""",
				(rs, rowNum) -> rs.getLong("telefone"),
				instancia
		);
	}

	@Override
	public boolean existsAny(String instancia, Collection<Long> telefones) {
		if (telefones == null || telefones.isEmpty()) {
			return false;
		}

		String placeholders = String.join(",", Collections.nCopies(telefones.size(), "?"));
		List<Object> args = new ArrayList<>();
		args.add(instancia);
		args.addAll(telefones);

		Long count = jdbcTemplate.queryForObject(
				"""
						SELECT COUNT(*)
						FROM bloqueio_atendimento
						WHERE instancia = ?
						  AND telefone IN (%s)
						""".formatted(placeholders),
				Long.class,
				args.toArray()
		);
		return count != null && count > 0;
	}

	@Override
	public void insert(String instancia, long telefone, boolean atendente) {
		jdbcTemplate.update(
				"""
						INSERT INTO bloqueio_atendimento (telefone, atendente, instancia)
						VALUES (?, ?, ?)
						""",
				telefone,
				atendente,
				instancia
		);
	}

	@Override
	public int deleteByInstanciaAndTelefones(String instancia, Collection<Long> telefones) {
		if (telefones == null || telefones.isEmpty()) {
			return 0;
		}

		String placeholders = String.join(",", Collections.nCopies(telefones.size(), "?"));
		List<Object> args = new ArrayList<>();
		args.add(instancia);
		args.addAll(telefones);

		return jdbcTemplate.update(
				"""
						DELETE FROM bloqueio_atendimento
						WHERE instancia = ?
						  AND telefone IN (%s)
						""".formatted(placeholders),
				args.toArray()
		);
	}
}
