package com.backend.dashboard.rastreio.tracking;

import com.backend.dashboard.rastreio.dto.TrackingDtos.TrackingEvent;
import com.backend.dashboard.rastreio.dto.TrackingDtos.TrackingSnapshot;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

/**
 * Enrichment de rastreio via OpenRouter (texto curto, em português).
 */
@Slf4j
@Component
public class TrackingAiEnricher {

	private static final String SYSTEM = """
			Você é um assistente de logística do Zennitex Dashboard.
			Com base nos eventos de rastreio (e opcionalmente markdown da página pública),
			escreva em português do Brasil:
			1) Um parágrafo curto (2–4 frases) explicando o status atual de forma clara para o cliente.
			2) Uma linha com próximo passo esperado, se fizer sentido.
			Não invente eventos que não estejam nos dados. Se os dados forem insuficientes, diga isso.
			Responda só o texto final, sem markdown de título.
			""";

	private final RestClient restClient;
	private final ObjectMapper objectMapper;
	private final String apiKey;
	private final String model;
	private final boolean enabled;

	public TrackingAiEnricher(
			ObjectMapper objectMapper,
			@Value("${application.tracking.ai.openrouter-api-key:}") String apiKey,
			@Value("${application.tracking.ai.openrouter-model:deepseek/deepseek-v4-flash}") String model,
			@Value("${application.tracking.ai.enabled:true}") boolean enabled
	) {
		this.objectMapper = objectMapper;
		this.apiKey = apiKey == null ? "" : apiKey.trim();
		this.model = model;
		this.enabled = enabled;
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(8_000);
		factory.setReadTimeout(60_000);
		this.restClient = RestClient.builder()
				.baseUrl("https://openrouter.ai/api/v1")
				.requestFactory(factory)
				.build();
	}

	public boolean isConfigured() {
		return enabled && StringUtils.hasText(apiKey);
	}

	public TrackingSnapshot enrich(TrackingSnapshot base, String pageMarkdown) {
		if (base == null || !isConfigured()) {
			return base;
		}
		try {
			String user = buildUserPrompt(base, pageMarkdown);
			String insight = chat(user);
			if (!StringUtils.hasText(insight)) {
				return base;
			}
			String source = StringUtils.hasText(pageMarkdown)
					? "melhor_rastreio+firecrawl+ai"
					: "melhor_rastreio+ai";
			return base.withAi(insight.trim(), source);
		} catch (Exception ex) {
			log.warn("AI enrich falhou código={}: {}", base.trackingCode(), ex.getMessage());
			return base;
		}
	}

	private String buildUserPrompt(TrackingSnapshot base, String pageMarkdown) {
		StringBuilder sb = new StringBuilder();
		sb.append("Código: ").append(base.trackingCode()).append('\n');
		sb.append("Status: ").append(base.status()).append(" / ").append(base.statusLabel()).append('\n');
		sb.append("URL: ").append(base.trackingUrl()).append('\n');
		if (base.estimatedDelivery() != null) {
			sb.append("Previsão: ").append(base.estimatedDelivery()).append('\n');
		}
		sb.append("Eventos:\n");
		if (base.events() == null || base.events().isEmpty()) {
			sb.append("- (nenhum)\n");
		} else {
			for (TrackingEvent e : base.events()) {
				sb.append("- ")
						.append(e.dataHora()).append(" | ")
						.append(e.descricao()).append(" | ")
						.append(e.detalhe()).append(" | ")
						.append(e.local())
						.append('\n');
			}
		}
		if (StringUtils.hasText(pageMarkdown)) {
			sb.append("\nConteúdo da página (Firecrawl):\n").append(pageMarkdown);
		}
		return sb.toString();
	}

	private String chat(String userMessage) {
		ArrayNode messages = objectMapper.createArrayNode();
		messages.add(objectMapper.createObjectNode().put("role", "system").put("content", SYSTEM));
		messages.add(objectMapper.createObjectNode().put("role", "user").put("content", userMessage));

		ObjectNode body = objectMapper.createObjectNode();
		body.put("model", model);
		body.set("messages", messages);

		String raw = restClient.post()
				.uri("/chat/completions")
				.contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON)
				.header("Authorization", "Bearer " + apiKey)
				.body(body)
				.retrieve()
				.body(String.class);

		JsonNode root = objectMapper.readTree(raw == null ? "{}" : raw);
		return root.path("choices").path(0).path("message").path("content").asText(null);
	}
}
