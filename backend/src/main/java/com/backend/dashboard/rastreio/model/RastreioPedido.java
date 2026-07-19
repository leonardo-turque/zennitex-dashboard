package com.backend.dashboard.rastreio.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "rastreios")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RastreioPedido {

	public enum Transportadora {
		MELHOR_ENVIO,
		CORREIOS
	}

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false)
	private String instancia;

	@Column(nullable = false, length = 11)
	private String cpf;

	@Column(name = "cliente_nome", nullable = false)
	private String clienteNome;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 32)
	private Transportadora transportadora;

	/** Código de rastreio (ex.: ME… / AA…BR) ou UUID da etiqueta Melhor Envio. */
	@Column(name = "codigo_rastreio", nullable = false)
	private String codigoRastreio;

	/** UUID da etiqueta Melhor Envio, quando resolvido. */
	@Column(name = "provider_order_id")
	private String providerOrderId;

	@Column(name = "produto_nome", nullable = false)
	private String produtoNome;

	@Column(name = "share_token", nullable = false, unique = true, length = 64)
	private String shareToken;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		createdAt = now;
		updatedAt = now;
		if (shareToken == null || shareToken.isBlank()) {
			shareToken = UUID.randomUUID().toString().replace("-", "");
		}
	}

	@PreUpdate
	void onUpdate() {
		updatedAt = Instant.now();
	}
}
