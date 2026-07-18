package com.backend.dashboard.auth.controller;

import com.backend.dashboard.auth.dto.AuthRequestDTO;
import com.backend.dashboard.auth.dto.AuthResponseDTO;
import com.backend.dashboard.auth.dto.GoogleAuthRequestDTO;
import com.backend.dashboard.auth.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

	private final AuthService authService;

	@PostMapping("/login/manual")
	public ResponseEntity<AuthResponseDTO> loginManual(@RequestBody AuthRequestDTO request) {
		log.info("POST /api/v1/auth/login/manual - email={}, instancia={}",
				request != null ? request.getEmail() : null,
				request != null ? request.getInstancia() : null);

		AuthResponseDTO response = authService.loginManual(request);
		log.info("Login manual concluído com sucesso para email={}",
				request != null ? request.getEmail() : null);
		return ResponseEntity.ok(response);
	}

	@PostMapping("/login/google")
	public ResponseEntity<AuthResponseDTO> loginGoogle(@RequestBody GoogleAuthRequestDTO request) {
		log.info("POST /api/v1/auth/login/google - email={}, googleTokenPresent={}",
				request != null ? request.getEmail() : null,
				request != null && request.getGoogleToken() != null && !request.getGoogleToken().isBlank());

		AuthResponseDTO response = authService.loginGoogle(request);
		log.info("Login Google concluído com sucesso para email={}",
				request != null ? request.getEmail() : null);
		return ResponseEntity.ok(response);
	}
}
