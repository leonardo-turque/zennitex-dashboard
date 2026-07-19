package com.backend.dashboard.dashboard.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Modelo de leitura da tabela {@code historico_mensagens} (database {@code postgres}).
 * Não é exposto na API — apenas suporte interno.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HistoricoMensagem {

	private Long id;
	private String instanceName;
	private Long numeroCliente;
	private String mensagemCliente;
	private String respostaAi;
	private Instant createdAt;
}
