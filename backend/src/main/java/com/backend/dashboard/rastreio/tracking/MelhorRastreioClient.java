package com.backend.dashboard.rastreio.tracking;

import com.backend.dashboard.rastreio.dto.TrackingDtos.TrackingEvent;
import com.backend.dashboard.rastreio.dto.TrackingDtos.TrackingSnapshot;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Cliente do Melhor Rastreio (GraphQL público do Melhor Envio) para busca por código de rastreio
 * (AP…, LGI-…, BUS-…, etc.), independente da conta OAuth de etiquetas.
 */
@Slf4j
@Component
public class MelhorRastreioClient {

	private static final String GRAPHQL_URL = "https://melhor-rastreio-api.melhorrastreio.com.br/graphql";
	private static final String SEARCH_PARCEL = """
			mutation searchParcel ($tracker: TrackerSearchInput!) {
			  result: searchParcel (tracker: $tracker) {
			    id
			    lastStatus
			    estimatedDelivery
			    trackers { type shippingService trackingCode }
			    trackingEvents {
			      trackerType
			      trackingCode
			      createdAt
			      description
			      title
			      to
			      from
			      additionalInfo
			      location { city state }
			    }
			  }
			}
			""";

	private final RestClient restClient;
	private final ObjectMapper objectMapper;

	public MelhorRastreioClient(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout(5_000);
		requestFactory.setReadTimeout(12_000);
		this.restClient = RestClient.builder()
				.baseUrl(GRAPHQL_URL)
				.requestFactory(requestFactory)
				.build();
	}

	public TrackingSnapshot fetchByTrackingCode(String rawCode) {
		String code = MelhorRastreioCarrierMatcher.normalize(rawCode);
		List<String> carriers = MelhorRastreioCarrierMatcher.carriersFromCode(code);
		String publicUrl = MelhorRastreioCarrierMatcher.publicUrl(code);

		if (carriers.isEmpty()) {
			return unavailable(
					code,
					publicUrl,
					"Código não reconhecido pelo Melhor Rastreio. Confira o formato (ex.: AP…BR, LGI-…, BUS-…)."
			);
		}

		Exception lastError = null;
		for (String carrier : carriers) {
			try {
				JsonNode result = searchParcel(code, carrier);
				if (result == null || result.isNull()) {
					continue;
				}
				return toSnapshot(code, carrier, publicUrl, result);
			} catch (Exception ex) {
				lastError = ex;
				log.warn("Melhor Rastreio falhou para {} / {}: {}", code, carrier, ex.getMessage());
			}
		}

		String reason = lastError != null
				? "Melhor Rastreio temporariamente indisponível (" + lastError.getMessage() + "). Abra o link público."
				: "Pacote sem dados no Melhor Rastreio ainda (pode demorar algumas horas após a postagem).";
		return unavailable(code, publicUrl, reason);
	}

	private JsonNode searchParcel(String code, String carrier) {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("query", SEARCH_PARCEL);
		body.put("variables", Map.of(
				"tracker", Map.of(
						"trackingCode", code,
						"type", carrier
				)
		));

		try {
			String response = restClient.post()
					.contentType(MediaType.APPLICATION_JSON)
					.accept(MediaType.APPLICATION_JSON)
					.header("Origin", "https://melhorrastreio.com.br")
					.header("Referer", "https://melhorrastreio.com.br/")
					.header("User-Agent", "Zennitex Dashboard (contato@zennitex.local)")
					.body(body)
					.retrieve()
					.body(String.class);

			JsonNode root = objectMapper.readTree(response == null ? "{}" : response);
			if (root.has("errors") && root.get("errors").isArray() && !root.get("errors").isEmpty()) {
				String msg = root.get("errors").get(0).path("message").asText("erro GraphQL");
				throw new IllegalStateException(msg);
			}
			JsonNode result = root.path("data").path("result");
			return result.isMissingNode() || result.isNull() ? null : result;
		} catch (RestClientResponseException ex) {
			throw new IllegalStateException("HTTP " + ex.getStatusCode().value(), ex);
		} catch (Exception ex) {
			if (ex instanceof IllegalStateException ise) {
				throw ise;
			}
			throw new IllegalStateException(ex.getMessage() == null ? "falha de rede" : ex.getMessage(), ex);
		}
	}

	private TrackingSnapshot toSnapshot(String code, String carrier, String publicUrl, JsonNode result) {
		String lastStatus = text(result, "lastStatus");
		List<TrackingEvent> events = new ArrayList<>();
		JsonNode eventsNode = result.get("trackingEvents");
		if (eventsNode != null && eventsNode.isArray()) {
			for (JsonNode event : eventsNode) {
				String title = text(event, "title");
				String description = text(event, "description");
				String local = locationLabel(event.get("location"));
				events.add(new TrackingEvent(
						text(event, "trackerType"),
						StringUtils.hasText(title) ? title : description,
						description,
						parseInstant(text(event, "createdAt")),
						local
				));
			}
		}

		String status = StringUtils.hasText(lastStatus) ? lastStatus : (events.isEmpty() ? "no_movement" : "in_transit");
		String statusLabel = events.isEmpty()
				? "Este pacote ainda não tem movimentação"
				: (StringUtils.hasText(lastStatus) ? lastStatus : "Em trânsito");

		Instant estimated = parseInstant(text(result, "estimatedDelivery"));

		return new TrackingSnapshot(
				status,
				statusLabel,
				code,
				publicUrl,
				null,
				null,
				estimated,
				events,
				"melhor_rastreio:" + carrier
		);
	}

	private static TrackingSnapshot unavailable(String code, String publicUrl, String message) {
		return new TrackingSnapshot(
				"unavailable",
				message,
				code,
				publicUrl,
				null,
				null,
				null,
				List.of(),
				"melhor_rastreio"
		);
	}

	private static String locationLabel(JsonNode location) {
		if (location == null || location.isNull()) {
			return null;
		}
		String city = text(location, "city");
		String state = text(location, "state");
		if (StringUtils.hasText(city) && StringUtils.hasText(state)) {
			return city + "/" + state;
		}
		return StringUtils.hasText(city) ? city : state;
	}

	private static String text(JsonNode node, String field) {
		if (node == null) {
			return null;
		}
		JsonNode v = node.get(field);
		if (v == null || v.isNull()) {
			return null;
		}
		String s = v.asText();
		return StringUtils.hasText(s) ? s : null;
	}

	private static Instant parseInstant(String value) {
		if (!StringUtils.hasText(value)) {
			return null;
		}
		try {
			return Instant.parse(value);
		} catch (Exception ex) {
			return null;
		}
	}
}
