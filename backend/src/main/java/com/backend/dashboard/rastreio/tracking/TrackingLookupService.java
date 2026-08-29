package com.backend.dashboard.rastreio.tracking;

import com.backend.dashboard.rastreio.dto.TrackingDtos.TrackingSnapshot;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Lookup único por código: Melhor Rastreio GraphQL → (opcional) Firecrawl → AI.
 * Sem APIs Melhor Envio OAuth / Correios CWS.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TrackingLookupService {

	private final MelhorRastreioClient melhorRastreioClient;
	private final FirecrawlClient firecrawlClient;
	private final TrackingAiEnricher trackingAiEnricher;

	@Value("${application.tracking.firecrawl.on-unavailable-only:true}")
	private boolean firecrawlOnUnavailableOnly;

	public TrackingSnapshot lookupByCodigo(String codigoRastreio) {
		TrackingSnapshot base = melhorRastreioClient.fetchByTrackingCode(codigoRastreio);
		String markdown = null;
		boolean shouldScrape = firecrawlClient.isConfigured()
				&& StringUtils.hasText(base.trackingUrl())
				&& (!firecrawlOnUnavailableOnly
				|| "unavailable".equalsIgnoreCase(base.status())
				|| base.events() == null
				|| base.events().isEmpty());

		if (shouldScrape) {
			markdown = firecrawlClient.scrapeMarkdown(base.trackingUrl());
			log.info("Firecrawl scrape código={} ok={}", codigoRastreio, StringUtils.hasText(markdown));
		}

		TrackingSnapshot enriched = trackingAiEnricher.enrich(base, markdown);
		if (enriched.aiInsight() == null && StringUtils.hasText(markdown) && !"unavailable".equalsIgnoreCase(base.status())) {
			return base.withAi(
					"Conteúdo público obtido via Firecrawl; AI não configurada (defina OPENROUTER_API_KEY).",
					"melhor_rastreio+firecrawl"
			);
		}
		return enriched;
	}
}
