package com.backend.dashboard.bloqueio.controller;

import com.backend.dashboard.bloqueio.dto.BloqueioCreateRequest;
import com.backend.dashboard.bloqueio.dto.BloqueioListResponse;
import com.backend.dashboard.bloqueio.service.BloqueioService;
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

@Slf4j
@RestController
@RequestMapping("/api/v1/bloqueio")
@RequiredArgsConstructor
public class BloqueioController {

	private final BloqueioService bloqueioService;

	@GetMapping
	public ResponseEntity<BloqueioListResponse> list(Authentication authentication) {
		String instancia = resolveInstancia(authentication);
		log.info("GET /api/v1/bloqueio — instancia={}", instancia);
		return ResponseEntity.ok(bloqueioService.listByInstancia(instancia));
	}

	@PostMapping
	public ResponseEntity<BloqueioListResponse> create(
			Authentication authentication,
			@RequestBody BloqueioCreateRequest request
	) {
		String instancia = resolveInstancia(authentication);
		String telefone = request != null ? request.getTelefone() : null;
		log.info("POST /api/v1/bloqueio — instancia={} telefone={}", instancia, telefone);
		BloqueioListResponse response = bloqueioService.create(instancia, telefone);
		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@DeleteMapping("/{telefone}")
	public ResponseEntity<Void> delete(
			Authentication authentication,
			@PathVariable("telefone") String telefone
	) {
		String instancia = resolveInstancia(authentication);
		log.info("DELETE /api/v1/bloqueio/{} — instancia={}", telefone, instancia);
		bloqueioService.deletePair(instancia, telefone);
		return ResponseEntity.noContent().build();
	}

	private String resolveInstancia(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof JwtPrincipal principal)) {
			throw new ResponseStatusException(
					HttpStatus.FORBIDDEN,
					"Claim instancia ausente no token JWT"
			);
		}

		if (!StringUtils.hasText(principal.instancia())) {
			throw new ResponseStatusException(
					HttpStatus.FORBIDDEN,
					"Claim instancia ausente no token JWT"
			);
		}

		return principal.instancia();
	}
}
