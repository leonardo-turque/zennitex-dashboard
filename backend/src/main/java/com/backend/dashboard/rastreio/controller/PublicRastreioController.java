package com.backend.dashboard.rastreio.controller;

import com.backend.dashboard.rastreio.dto.TrackingDtos.PublicRastreioByCpfResponse;
import com.backend.dashboard.rastreio.dto.TrackingDtos.RastreioDetail;
import com.backend.dashboard.rastreio.service.RastreioService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/v1/public/rastreios")
@RequiredArgsConstructor
public class PublicRastreioController {

	private final RastreioService rastreioService;

	/**
	 * API aberta: todos os pedidos do CPF na instância + links de compartilhamento.
	 */
	@GetMapping
	public ResponseEntity<PublicRastreioByCpfResponse> byCpfAndInstancia(
			@RequestParam("cpf") String cpf,
			@RequestParam("instancia") String instancia
	) {
		log.info("GET /api/v1/public/rastreios cpf={} instancia={}", cpf, instancia);
		return ResponseEntity.ok(rastreioService.publicByCpfAndInstancia(cpf, instancia));
	}

	@GetMapping("/share/{shareToken}")
	public ResponseEntity<RastreioDetail> byShareToken(@PathVariable("shareToken") String shareToken) {
		return ResponseEntity.ok(rastreioService.publicByShareToken(shareToken));
	}
}
