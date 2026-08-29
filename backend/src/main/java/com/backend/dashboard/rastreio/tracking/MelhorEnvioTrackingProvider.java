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
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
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
 * Integração Melhor Envio + Melhor Rastreio:
 * <ol>
 *   <li>API da conta (etiqueta UUID / protocolo / tracking da loja)</li>
 *   <li>Fallback público Melhor Rastreio por código (AP…, LGI-…, BUS-…)</li>
 * </ol>
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "application.tracking", name = "legacy-apis-enabled", havingValue = "true")
public class MelhorEnvioTrackingProvider implements TrackingProvider {

	private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
	private static final DateTimeFormatter ME_DT =
			DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

	private final RestClient restClient;
	private final ObjectMapper objectMapper;
	private final MelhorRastreioClient melhorRastreioClient;
	private final String accessToken;
	private final String userAgent;
	private final boolean accountApiEnabled;

	public MelhorEnvioTrackingProvider(
			ObjectMapper objectMapper,
			MelhorRastreioClient melhorRastreioClient,
			@Value("${application.tracking.melhor-envio.access-token:}") String accessToken,
			@Value("${application.tracking.melhor-envio.user-agent:Zennitex Dashboard (dev@zennitex.local)}") String userAgent
	) {
		this.objectMapper = objectMapper;
		this.melhorRastreioClient = melhorRastreioClient;
		this.accessToken = accessToken == null ? "" : accessToken.trim();
		this.userAgent = userAgent;
		this.accountApiEnabled = StringUtils.hasText(this.accessToken);
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout(8_000);
		requestFactory.setReadTimeout(15_000);
		this.restClient = RestClient.builder()
				.baseUrl("https://melhorenvio.com.br")
				.requestFactory(requestFactory)
				.build();
	}

	@Override
	public RastreioPedido.Transportadora supports() {
		return RastreioPedido.Transportadora.MELHOR_ENVIO;
	}

	@Override
	public TrackingSnapshot fetch(RastreioPedido pedido) {
		String codigo = pedido.getCodigoRastreio() == null ? "" : pedido.getCodigoRastreio().trim();

		if (accountApiEnabled) {
			try {
				return fetchFromAccountApi(pedido);
			} catch (ResponseStatusException ex) {
				if (ex.getStatusCode() != HttpStatus.NOT_FOUND) {
					log.warn("Melhor Envio conta falhou ({}), tentando Melhor Rastreio: {}",
							ex.getStatusCode().value(), ex.getReason());
				} else {
					log.info("Etiqueta não encontrada na conta ME para {}; consultando Melhor Rastreio", codigo);
				}
			} catch (Exception ex) {
				log.warn("Melhor Envio conta falhou, tentando Melhor Rastreio: {}", ex.getMessage());
			}
		}

		return melhorRastreioClient.fetchByTrackingCode(codigo);
	}

	private TrackingSnapshot fetchFromAccountApi(RastreioPedido pedido) {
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
				? MelhorRastreioCarrierMatcher.publicUrl(trackingCode)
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
					.header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
					.header("Authorization", "Bearer " + accessToken)
					.header("User-Agent", userAgent)
					.retrieve()
					.body(String.class);

			JsonNode root = objectMapper.readTree(body == null ? "[]" : body);
			JsonNode first = firstSearchHit(root);
			if (first == null) {
				log.warn("Melhor Envio search vazio para q={} body={}", codigo, body);
				throw new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Etiqueta não encontrada na conta Melhor Envio do token para: " + codigo
				);
			}
			String id = first.path("id").asText(null);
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

	private static JsonNode firstSearchHit(JsonNode root) {
		if (root == null || root.isNull()) {
			return null;
		}
		if (root.isArray()) {
			return root.isEmpty() ? null : root.get(0);
		}
		for (String key : List.of("data", "items", "orders")) {
			JsonNode nested = root.get(key);
			if (nested != null && nested.isArray() && !nested.isEmpty()) {
				return nested.get(0);
			}
		}
		if (root.hasNonNull("id")) {
			return root;
		}
		return null;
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
