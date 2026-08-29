package com.backend.dashboard.rastreio.tracking;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cliente Firecrawl (scrape) para enriquecer páginas públicas de rastreio.
 * Sem {@code FIRECRAWL_API_KEY}, fica desligado e o fluxo usa só Melhor Rastreio GraphQL.
 */
@Slf4j
@Component
public class FirecrawlClient {

	private final RestClient restClient;
	private final ObjectMapper objectMapper;
	private final String apiKey;

	public FirecrawlClient(
			ObjectMapper objectMapper,
			@Value("${application.tracking.firecrawl.api-key:}") String apiKey,
			@Value("${application.tracking.firecrawl.base-url:https://api.firecrawl.dev}") String baseUrl
	) {
		this.objectMapper = objectMapper;
		this.apiKey = apiKey == null ? "" : apiKey.trim();
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(8_000);
		factory.setReadTimeout(45_000);
		this.restClient = RestClient.builder()
				.baseUrl(baseUrl.replaceAll("/$", ""))
				.requestFactory(factory)
				.build();
	}

	public boolean isConfigured() {
		return StringUtils.hasText(apiKey);
	}

	/**
	 * @return markdown da página, ou {@code null} se falhar / não configurado
	 */
	public String scrapeMarkdown(String url) {
		if (!isConfigured() || !StringUtils.hasText(url)) {
			return null;
		}
		try {
			Map<String, Object> body = new LinkedHashMap<>();
			body.put("url", url);
			body.put("formats", java.util.List.of("markdown"));
			body.put("onlyMainContent", true);

			String raw = restClient.post()
					.uri("/v1/scrape")
					.contentType(MediaType.APPLICATION_JSON)
					.accept(MediaType.APPLICATION_JSON)
					.header("Authorization", "Bearer " + apiKey)
					.body(body)
					.retrieve()
					.body(String.class);

			JsonNode root = objectMapper.readTree(raw == null ? "{}" : raw);
			JsonNode data = root.path("data");
			String markdown = text(data, "markdown");
			if (!StringUtils.hasText(markdown)) {
				markdown = text(data, "content");
			}
			if (StringUtils.hasText(markdown) && markdown.length() > 12_000) {
				return markdown.substring(0, 12_000) + "\n…";
			}
			return markdown;
		} catch (Exception ex) {
			log.warn("Firecrawl scrape falhou url={}: {}", url, ex.getMessage());
			return null;
		}
	}

	private static String text(JsonNode node, String field) {
		if (node == null || node.isMissingNode()) {
			return null;
		}
		JsonNode v = node.get(field);
		if (v == null || v.isNull()) {
			return null;
		}
		String s = v.asText();
		return StringUtils.hasText(s) ? s : null;
	}
}
