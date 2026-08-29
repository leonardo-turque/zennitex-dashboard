package com.backend.dashboard.rastreio.dto;

import java.time.Instant;
import java.util.List;

public final class TrackingDtos {

	private TrackingDtos() {
	}

	public record TrackingEvent(
			String codigo,
			String descricao,
			String detalhe,
			Instant dataHora,
			String local
	) {
	}

	public record TrackingSnapshot(
			String status,
			String statusLabel,
			String trackingCode,
			String trackingUrl,
			Instant postedAt,
			Instant deliveredAt,
			Instant estimatedDelivery,
			List<TrackingEvent> events,
			String providerRawHint,
			String aiInsight,
			String enrichmentSource
	) {
		public TrackingSnapshot(
				String status,
				String statusLabel,
				String trackingCode,
				String trackingUrl,
				Instant postedAt,
				Instant deliveredAt,
				Instant estimatedDelivery,
				List<TrackingEvent> events,
				String providerRawHint
		) {
			this(status, statusLabel, trackingCode, trackingUrl, postedAt, deliveredAt,
					estimatedDelivery, events, providerRawHint, null, null);
		}

		public TrackingSnapshot withAi(String insight, String source) {
			return new TrackingSnapshot(
					status, statusLabel, trackingCode, trackingUrl,
					postedAt, deliveredAt, estimatedDelivery, events, providerRawHint,
					insight, source
			);
		}
	}

	public record RastreioSummary(
			String id,
			String cpf,
			String clienteNome,
			String transportadora,
			String codigoRastreio,
			String produtoNome,
			String shareToken,
			String sharePath,
			Instant createdAt
	) {
	}

	public record RastreioDetail(
			RastreioSummary pedido,
			TrackingSnapshot tracking
	) {
	}

	public record RastreioListResponse(List<RastreioSummary> items) {
	}

	public record CreateRastreioRequest(
			String cpf,
			String clienteNome,
			String transportadora,
			String codigoRastreio,
			String produtoNome
	) {
	}

	public record PublicRastreioByCpfResponse(
			String cpf,
			String instancia,
			List<PublicPedidoItem> pedidos
	) {
	}

	/** Body JSON opcional para n8n (POST) — aliases aceitos no controller. */
	public record PublicByCpfBody(
			String cpf,
			String documento,
			String instancia
	) {
	}

	public record PublicLookupBody(
			String codigo,
			String codigoRastreio,
			String trackingCode,
			String code
	) {
	}

	public record PublicPedidoItem(
			String id,
			String clienteNome,
			String transportadora,
			String codigoRastreio,
			String produtoNome,
			String shareToken,
			String shareUrl,
			String sharePath,
			TrackingSnapshot tracking
	) {
	}
}
