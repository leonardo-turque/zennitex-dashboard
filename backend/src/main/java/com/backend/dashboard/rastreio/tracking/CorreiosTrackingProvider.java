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

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Cliente Correios SRO (Rastro v1) — autenticação via API Token.
 * Docs: POST /token/v1/autentica + GET /srorastro/v1/objetos/{codigo}?resultado=T
 */
@Slf4j
@Component
public class CorreiosTrackingProvider implements TrackingProvider {

	private final ObjectMapper objectMapper;
	private final RestClient tokenClient;
	private final RestClient rastroClient;
	private final String usuario;
	private final String codigoAcesso;
	private final boolean enabled;
	private final AtomicReference<CachedToken> cachedToken = new AtomicReference<>();

	public CorreiosTrackingProvider(
			ObjectMapper objectMapper,
			@Value("${application.tracking.correios.token-base-url:https://api.correios.com.br/token}") String tokenBaseUrl,
			@Value("${application.tracking.correios.rastro-base-url:https://api.correios.com.br/srorastro}") String rastroBaseUrl,
			@Value("${application.tracking.correios.usuario:}") String usuario,
			@Value("${application.tracking.correios.codigo-acesso:}") String codigoAcesso
	) {
		this.objectMapper = objectMapper;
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
		if (!enabled) {
			throw new ResponseStatusException(
					HttpStatus.SERVICE_UNAVAILABLE,
					"Correios não configurado: defina application.tracking.correios.usuario e codigo-acesso"
			);
		}

		String codigo = pedido.getCodigoRastreio().trim().toUpperCase();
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
					"Falha ao consultar Correios: " + ex.getStatusCode().value()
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
			if (!StringUtils.hasText(token)) {
				throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Correios não retornou token");
			}
			Instant exp = parseInstant(expiraEm);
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

	private static String nonBlank(String value) {
		return StringUtils.hasText(value) ? value : "";
	}

	private record CachedToken(String token, Instant expiresAt) {
	}
}
