package com.backend.dashboard.rastreio.controller;

import com.backend.dashboard.rastreio.dto.TrackingDtos.CreateRastreioRequest;
import com.backend.dashboard.rastreio.dto.TrackingDtos.RastreioDetail;
import com.backend.dashboard.rastreio.dto.TrackingDtos.RastreioListResponse;
import com.backend.dashboard.rastreio.dto.TrackingDtos.RastreioSummary;
import com.backend.dashboard.rastreio.service.RastreioService;
import com.backend.dashboard.security.JwtPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/rastreios")
@RequiredArgsConstructor
public class RastreioController {

	private final RastreioService rastreioService;

	@GetMapping
	public ResponseEntity<RastreioListResponse> list(Authentication authentication) {
		String instancia = resolveInstancia(authentication);
		return ResponseEntity.ok(rastreioService.list(instancia));
	}

	@PostMapping
	public ResponseEntity<RastreioSummary> create(
			Authentication authentication,
			@RequestBody CreateRastreioRequest request
	) {
		String instancia = resolveInstancia(authentication);
		RastreioSummary created = rastreioService.create(instancia, request);
		return ResponseEntity.status(HttpStatus.CREATED).body(created);
	}

	@GetMapping("/{id}")
	public ResponseEntity<RastreioDetail> detail(
			Authentication authentication,
			@PathVariable("id") UUID id
	) {
		String instancia = resolveInstancia(authentication);
		return ResponseEntity.ok(rastreioService.detail(instancia, id));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(
			Authentication authentication,
			@PathVariable("id") UUID id
	) {
		String instancia = resolveInstancia(authentication);
		rastreioService.delete(instancia, id);
		return ResponseEntity.noContent().build();
	}

	private String resolveInstancia(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof JwtPrincipal principal)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Claim instancia ausente no token JWT");
		}
		if (!StringUtils.hasText(principal.instancia())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Claim instancia ausente no token JWT");
		}
		return principal.instancia();
	}
}
