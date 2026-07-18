package com.backend.dashboard.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

/**
 * DataSource secundário apontando para a database {@code postgres}
 * (tabela {@code historico_mensagens} — somente leitura).
 */
@Configuration
public class PostgresDataSourceConfig {

	@Bean
	@ConfigurationProperties("application.datasource.postgres")
	public DataSourceProperties postgresDataSourceProperties() {
		return new DataSourceProperties();
	}

	@Bean(name = "postgresDataSource")
	public DataSource postgresDataSource() {
		return postgresDataSourceProperties()
				.initializeDataSourceBuilder()
				.build();
	}

	@Bean(name = "postgresJdbcTemplate")
	public JdbcTemplate postgresJdbcTemplate(
			@Qualifier("postgresDataSource") DataSource postgresDataSource
	) {
		return new JdbcTemplate(postgresDataSource);
	}
}
