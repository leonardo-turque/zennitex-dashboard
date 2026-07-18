package com.backend.dashboard.dashboard.controller;

import com.backend.dashboard.dashboard.dto.DashboardOverviewResponse;
import com.backend.dashboard.dashboard.service.DashboardService;
import com.backend.dashboard.security.JwtPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {

	private final DashboardService dashboardService;

	@GetMapping("/overview")
	public ResponseEntity<DashboardOverviewResponse> overview(Authentication authentication) {
		String instancia = resolveInstancia(authentication);
		log.info("GET /api/v1/dashboard/overview — instancia={}", instancia);

		DashboardOverviewResponse response = dashboardService.getOverview(instancia);
		return ResponseEntity.ok(response);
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
