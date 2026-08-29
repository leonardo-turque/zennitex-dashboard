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
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Correios SRO oficial + fallback Melhor Rastreio (quando CWS API 87 está restrita / 403).
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "application.tracking", name = "legacy-apis-enabled", havingValue = "true")
public class CorreiosTrackingProvider implements TrackingProvider {

	private final ObjectMapper objectMapper;
	private final RestClient tokenClient;
	private final RestClient rastroClient;
	private final MelhorRastreioClient melhorRastreioClient;
	private final String usuario;
	private final String codigoAcesso;
	private final boolean enabled;
	private final AtomicReference<CachedToken> cachedToken = new AtomicReference<>();

	public CorreiosTrackingProvider(
			ObjectMapper objectMapper,
			MelhorRastreioClient melhorRastreioClient,
			@Value("${application.tracking.correios.token-base-url:https://api.correios.com.br/token}") String tokenBaseUrl,
			@Value("${application.tracking.correios.rastro-base-url:https://api.correios.com.br/srorastro}") String rastroBaseUrl,
			@Value("${application.tracking.correios.usuario:}") String usuario,
			@Value("${application.tracking.correios.codigo-acesso:}") String codigoAcesso
	) {
		this.objectMapper = objectMapper;
		this.melhorRastreioClient = melhorRastreioClient;
		this.usuario = usuario == null ? "" : usuario.trim();
		this.codigoAcesso = codigoAcesso == null ? "" : codigoAcesso.trim();
		this.enabled = StringUtils.hasText(this.usuario) && StringUtils.hasText(this.codigoAcesso);
		this.tokenClient = RestClient.builder().baseUrl(tokenBaseUrl.replaceAll("/$", "")).build();
		this.rastroClient = RestClient.builder().baseUrl(rastroBaseUrl.replaceAll("/$", "")).build();
	}

	@Override
	public RastreioPedido.Transportadora supports() {
		return RastreioPedido.Transportadora.CORREIOS;
	}

	@Override
	public TrackingSnapshot fetch(RastreioPedido pedido) {
		String codigo = pedido.getCodigoRastreio().trim().toUpperCase();

		if (enabled) {
			try {
				return fetchOfficial(codigo);
			} catch (ResponseStatusException ex) {
				log.warn("Correios SRO falhou ({}), fallback Melhor Rastreio: {}",
						ex.getStatusCode().value(), ex.getReason());
			} catch (Exception ex) {
				log.warn("Correios SRO falhou, fallback Melhor Rastreio: {}", ex.getMessage());
			}
		} else {
			log.info("Correios CWS não configurado; usando Melhor Rastreio para {}", codigo);
		}

		TrackingSnapshot fallback = melhorRastreioClient.fetchByTrackingCode(codigo);
		if (fallback != null && !"unavailable".equalsIgnoreCase(fallback.status())) {
			return fallback;
		}
		String publicUrl = "https://rastreamento.correios.com.br/app/index.php?objeto=" + codigo;
		String reason = enabled
				? "API Correios SRO restrita neste CNPJ (GTW-012 / API 87). Contrate SRO no portal ou use o link público. Melhor Rastreio ainda sem eventos."
				: "Correios CWS não configurado e Melhor Rastreio sem eventos ainda.";
		return new TrackingSnapshot(
				"unavailable",
				reason,
				codigo,
				publicUrl,
				null,
				null,
				null,
				List.of(),
				"correios_fallback"
		);
	}

	private TrackingSnapshot fetchOfficial(String codigo) {
		String bearer = obtainToken();
		try {
			String body = rastroClient.get()
					.uri(uriBuilder -> uriBuilder
							.path("/v1/objetos/{codigo}")
							.queryParam("resultado", "T")
							.build(codigo))
					.accept(MediaType.APPLICATION_JSON)
					.header("Authorization", "Bearer " + bearer)
					.retrieve()
					.body(String.class);

			JsonNode root = objectMapper.readTree(body == null ? "{}" : body);
			JsonNode objetos = root.path("objetos");
			if (!objetos.isArray() || objetos.isEmpty()) {
				throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Objeto Correios não encontrado: " + codigo);
			}

			JsonNode objeto = objetos.get(0);
			// Mensagem de erro no objeto (ex.: código inválido)
			if (objeto.has("mensagem") && !objeto.path("eventos").isArray()) {
				throw new ResponseStatusException(HttpStatus.NOT_FOUND, objeto.path("mensagem").asText("Objeto sem eventos"));
			}

			List<TrackingEvent> events = new ArrayList<>();
			JsonNode eventos = objeto.path("eventos");
			if (eventos.isArray()) {
				for (JsonNode ev : eventos) {
					String local = null;
					JsonNode unidade = ev.path("unidade").path("endereco");
					if (!unidade.isMissingNode()) {
						local = String.join(" / ",
								nonBlank(unidade.path("cidade").asText(null)),
								nonBlank(unidade.path("uf").asText(null))
						).replaceAll("(^ / | / $)", "");
					}
					events.add(new TrackingEvent(
							ev.path("codigo").asText(null),
							ev.path("descricao").asText(null),
							ev.path("detalhe").asText(null),
							parseInstant(ev.path("dtHrCriado").asText(null)),
							local
					));
				}
			}

			String statusDesc = events.isEmpty() ? "Sem eventos" : events.getFirst().descricao();
			Instant estimated = parseInstant(objeto.path("dtPrevista").asText(null));
			Instant delivered = events.stream()
					.filter(e -> e.descricao() != null && e.descricao().toLowerCase().contains("entregue"))
					.map(TrackingEvent::dataHora)
					.findFirst()
					.orElse(null);

			return new TrackingSnapshot(
					statusDesc,
					statusDesc,
					codigo,
					"https://rastreamento.correios.com.br/app/index.php?objeto=" + codigo,
					events.isEmpty() ? null : events.getLast().dataHora(),
					delivered,
					estimated,
					events,
					"correios_sro"
			);
		} catch (ResponseStatusException ex) {
			throw ex;
		} catch (RestClientResponseException ex) {
			log.error("Correios rastro failed: {} {}", ex.getStatusCode(), ex.getResponseBodyAsString());
			throw new ResponseStatusException(
					HttpStatus.BAD_GATEWAY,
					"Falha ao consultar Correios: " + ex.getStatusCode().value() + " " + shortBody(ex.getResponseBodyAsString())
			);
		} catch (Exception ex) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Falha ao consultar Correios: " + ex.getMessage());
		}
	}

	private String obtainToken() {
		CachedToken current = cachedToken.get();
		if (current != null && current.expiresAt().isAfter(Instant.now().plusSeconds(60))) {
			return current.token();
		}

		String basic = Base64.getEncoder().encodeToString(
				(usuario + ":" + codigoAcesso).getBytes(StandardCharsets.UTF_8)
		);

		try {
			String body = tokenClient.post()
					.uri("/v1/autentica")
					.accept(MediaType.APPLICATION_JSON)
					.header("Authorization", "Basic " + basic)
					.retrieve()
					.body(String.class);

			JsonNode root = objectMapper.readTree(body == null ? "{}" : body);
			String token = root.path("token").asText(null);
			String expiraEm = root.path("expiraEm").asText(null);
			String zoneOffset = root.path("zoneOffset").asText("-03:00");
			if (!StringUtils.hasText(token)) {
				throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Correios não retornou token");
			}
			Instant exp = parseInstantWithOffset(expiraEm, zoneOffset);
			if (exp == null) {
				exp = Instant.now().plusSeconds(3500);
			}
			cachedToken.set(new CachedToken(token, exp));
			return token;
		} catch (ResponseStatusException ex) {
			throw ex;
		} catch (RestClientResponseException ex) {
			log.error("Correios token failed: {} {}", ex.getStatusCode(), ex.getResponseBodyAsString());
			throw new ResponseStatusException(
					HttpStatus.BAD_GATEWAY,
					"Falha ao autenticar nos Correios: " + ex.getStatusCode().value()
			);
		} catch (Exception ex) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Falha ao autenticar nos Correios: " + ex.getMessage());
		}
	}

	private static Instant parseInstantWithOffset(String value, String zoneOffset) {
		if (!StringUtils.hasText(value)) {
			return null;
		}
		Instant parsed = parseInstant(value);
		if (parsed != null) {
			return parsed;
		}
		try {
			LocalDateTime ldt = LocalDateTime.parse(value, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
			ZoneOffset offset = ZoneOffset.of(StringUtils.hasText(zoneOffset) ? zoneOffset : "-03:00");
			return ldt.toInstant(offset);
		} catch (Exception ex) {
			return null;
		}
	}

	private static Instant parseInstant(String value) {
		if (!StringUtils.hasText(value)) {
			return null;
		}
		try {
			return Instant.parse(value);
		} catch (Exception ex) {
			try {
				return LocalDateTime.parse(value, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
						.toInstant(ZoneOffset.of("-03:00"));
			} catch (Exception ex2) {
				return null;
			}
		}
	}

	private static String nonBlank(String value) {
		return StringUtils.hasText(value) ? value : "";
	}

	private static String shortBody(String body) {
		if (!StringUtils.hasText(body)) {
			return "";
		}
		return body.length() > 180 ? body.substring(0, 180) : body;
	}

	private record CachedToken(String token, Instant expiresAt) {
	}
}
