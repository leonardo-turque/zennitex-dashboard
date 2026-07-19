package com.backend.dashboard.rastreio.tracking;

import com.backend.dashboard.rastreio.dto.TrackingDtos.TrackingEvent;
import com.backend.dashboard.rastreio.dto.TrackingDtos.TrackingSnapshot;
import com.backend.dashboard.rastreio.model.RastreioPedido;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Cliente Melhor Envio — docs oficiais:
 * <ul>
 *   <li>POST /api/v2/me/shipment/tracking — status por UUID da etiqueta</li>
 *   <li>GET /api/v2/me/orders/search?q= — resolve UUID a partir do código de rastreio</li>
 * </ul>
 */
@Slf4j
@Component
public class MelhorEnvioTrackingProvider implements TrackingProvider {

	private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
	private static final DateTimeFormatter ME_DT =
			DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

	private final RestClient restClient;
	private final ObjectMapper objectMapper;
	private final String accessToken;
	private final String userAgent;
	private final boolean enabled;

	public MelhorEnvioTrackingProvider(
			ObjectMapper objectMapper,
			@Value("${application.tracking.melhor-envio.base-url:https://melhorenvio.com.br}") String baseUrl,
			@Value("${application.tracking.melhor-envio.access-token:}") String accessToken,
			@Value("${application.tracking.melhor-envio.user-agent:Zennitex Dashboard (dev@zennitex.local)}") String userAgent
	) {
		this.objectMapper = objectMapper;
		this.accessToken = accessToken == null ? "" : accessToken.trim();
		this.userAgent = userAgent;
		this.enabled = StringUtils.hasText(this.accessToken);
		this.restClient = RestClient.builder()
				.baseUrl(baseUrl.replaceAll("/$", ""))
				.build();
	}

	@Override
	public RastreioPedido.Transportadora supports() {
		return RastreioPedido.Transportadora.MELHOR_ENVIO;
	}

	@Override
	public TrackingSnapshot fetch(RastreioPedido pedido) {
		if (!enabled) {
			throw new ResponseStatusException(
					HttpStatus.SERVICE_UNAVAILABLE,
					"Melhor Envio não configurado: defina application.tracking.melhor-envio.access-token"
			);
		}

		String orderId = resolveOrderId(pedido);
		JsonNode trackingNode = fetchTrackingByOrderId(orderId);

		String trackingCode = text(trackingNode, "tracking");
		if (!StringUtils.hasText(trackingCode)) {
			trackingCode = text(trackingNode, "melhorenvio_tracking");
		}
		if (!StringUtils.hasText(trackingCode)) {
			trackingCode = pedido.getCodigoRastreio();
		}

		String status = text(trackingNode, "status");
		Instant postedAt = parseMeDate(text(trackingNode, "posted_at"));
		Instant deliveredAt = parseMeDate(text(trackingNode, "delivered_at"));

		List<TrackingEvent> events = new ArrayList<>();
		events.add(new TrackingEvent(
				status,
				statusLabel(status),
				"Protocolo: " + text(trackingNode, "protocol"),
				postedAt != null ? postedAt : parseMeDate(text(trackingNode, "created_at")),
				"Melhor Envio"
		));

		String trackingUrl = StringUtils.hasText(trackingCode)
				? "https://www.melhorrastreio.com.br/rastreio/" + trackingCode
				: null;

		if (StringUtils.hasText(orderId) && !orderId.equals(pedido.getProviderOrderId())) {
			pedido.setProviderOrderId(orderId);
		}

		return new TrackingSnapshot(
				status,
				statusLabel(status),
				trackingCode,
				trackingUrl,
				postedAt,
				deliveredAt,
				null,
				events,
				"melhor_envio"
		);
	}

	private String resolveOrderId(RastreioPedido pedido) {
		if (StringUtils.hasText(pedido.getProviderOrderId()) && looksLikeUuid(pedido.getProviderOrderId())) {
			return pedido.getProviderOrderId().trim();
		}
		String codigo = pedido.getCodigoRastreio().trim();
		if (looksLikeUuid(codigo)) {
			return codigo;
		}

		try {
			String body = restClient.get()
					.uri(uriBuilder -> uriBuilder.path("/api/v2/me/orders/search").queryParam("q", codigo).build())
					.accept(MediaType.APPLICATION_JSON)
					.header("Authorization", "Bearer " + accessToken)
					.header("User-Agent", userAgent)
					.retrieve()
					.body(String.class);

			JsonNode root = objectMapper.readTree(body == null ? "[]" : body);
			if (!root.isArray() || root.isEmpty()) {
				throw new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Etiqueta Melhor Envio não encontrada para: " + codigo
				);
			}
			String id = root.get(0).path("id").asText(null);
			if (!StringUtils.hasText(id)) {
				throw new ResponseStatusException(
						HttpStatus.BAD_GATEWAY,
						"Resposta Melhor Envio sem id de etiqueta"
				);
			}
			return id;
		} catch (ResponseStatusException ex) {
			throw ex;
		} catch (RestClientResponseException ex) {
			log.error("Melhor Envio search failed: {} {}", ex.getStatusCode(), ex.getResponseBodyAsString());
			throw new ResponseStatusException(
					HttpStatus.BAD_GATEWAY,
					"Falha ao consultar Melhor Envio (search): " + ex.getStatusCode().value()
			);
		} catch (Exception ex) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Falha ao consultar Melhor Envio: " + ex.getMessage());
		}
	}

	private JsonNode fetchTrackingByOrderId(String orderId) {
		try {
			String body = restClient.post()
					.uri("/api/v2/me/shipment/tracking")
					.contentType(MediaType.APPLICATION_JSON)
					.accept(MediaType.APPLICATION_JSON)
					.header("Authorization", "Bearer " + accessToken)
					.header("User-Agent", userAgent)
					.body(Map.of("orders", List.of(orderId)))
					.retrieve()
					.body(String.class);

			JsonNode root = objectMapper.readTree(body == null ? "{}" : body);
			JsonNode node = root.get(orderId);
			if (node == null || node.isNull()) {
				var names = root.propertyNames();
				if (names != null && !names.isEmpty()) {
					node = root.get(names.iterator().next());
				}
			}
			if (node == null || node.isNull()) {
				throw new ResponseStatusException(
						HttpStatus.BAD_GATEWAY,
						"Resposta Melhor Envio de tracking vazia"
				);
			}
			return node;
		} catch (ResponseStatusException ex) {
			throw ex;
		} catch (RestClientResponseException ex) {
			log.error("Melhor Envio tracking failed: {} {}", ex.getStatusCode(), ex.getResponseBodyAsString());
			throw new ResponseStatusException(
					HttpStatus.BAD_GATEWAY,
					"Falha ao consultar Melhor Envio (tracking): " + ex.getStatusCode().value()
			);
		} catch (Exception ex) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Falha ao consultar Melhor Envio: " + ex.getMessage());
		}
	}

	private static boolean looksLikeUuid(String value) {
		try {
			UUID.fromString(value.trim());
			return true;
		} catch (Exception ex) {
			return false;
		}
	}

	private static String text(JsonNode node, String field) {
		JsonNode v = node.get(field);
		if (v == null || v.isNull()) {
			return null;
		}
		String s = v.asText();
		return StringUtils.hasText(s) ? s : null;
	}

	private static Instant parseMeDate(String value) {
		if (!StringUtils.hasText(value)) {
			return null;
		}
		try {
			return LocalDateTime.parse(value, ME_DT).atZone(ZONE).toInstant();
		} catch (Exception ex) {
			try {
				return Instant.parse(value);
			} catch (Exception ignored) {
				return null;
			}
		}
	}

	private static String statusLabel(String status) {
		if (status == null) {
			return "Desconhecido";
		}
		return switch (status) {
			case "pending" -> "Pendente";
			case "released" -> "Liberado";
			case "generated" -> "Gerado";
			case "posted" -> "Postado";
			case "delivered" -> "Entregue";
			case "canceled", "cancelled" -> "Cancelado";
			case "undelivered" -> "Não entregue";
			case "suspended" -> "Suspenso";
			case "expired" -> "Expirado";
			default -> status;
		};
	}
}
