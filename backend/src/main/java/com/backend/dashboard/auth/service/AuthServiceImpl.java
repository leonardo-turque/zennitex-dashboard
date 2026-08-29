package com.backend.dashboard.auth.service;

import com.backend.dashboard.auth.dto.AuthRequestDTO;
import com.backend.dashboard.auth.dto.AuthResponseDTO;
import com.backend.dashboard.auth.dto.GoogleAuthRequestDTO;
import com.backend.dashboard.common.InstanciaNormalizer;
import com.backend.dashboard.security.JwtService;
import com.backend.dashboard.user.entity.User;
import com.backend.dashboard.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

	private final UserRepository userRepository;
	private final JwtService jwtService;

	@Override
	public AuthResponseDTO loginManual(AuthRequestDTO request) {
		if (request == null
				|| !StringUtils.hasText(request.getEmail())
				|| !StringUtils.hasText(request.getInstancia())) {
			log.error("Login manual inválido: email ou instancia ausentes");
			throw new ResponseStatusException(
					HttpStatus.UNAUTHORIZED,
					"Credenciais inválidas: email e instancia são obrigatórios"
			);
		}

		String email = request.getEmail().trim();
		String instancia = InstanciaNormalizer.canonicalize(request.getInstancia());
		log.info("Buscando usuário por email={} e instancia={}", email, instancia);

		Optional<User> userOptional = userRepository.findByEmailAndInstancia(email, instancia);

		if (userOptional.isEmpty()) {
			log.error("Usuário não encontrado para email={} e instancia={}", email, instancia);
			throw new ResponseStatusException(
					HttpStatus.UNAUTHORIZED,
					"Usuário não encontrado para o email e instancia informados"
			);
		}

		User user = userOptional.get();
		String canonical = InstanciaNormalizer.canonicalize(user.getInstancia());
		log.info("Usuário encontrado após SELECT - email={}, instancia={}", user.getEmail(), canonical);
		return issueToken(user.getEmail(), canonical);
	}

	@Override
	public AuthResponseDTO loginGoogle(GoogleAuthRequestDTO request) {
		if (request == null
				|| !StringUtils.hasText(request.getGoogleToken())
				|| !StringUtils.hasText(request.getEmail())) {
			log.error("Login Google inválido: googleToken ou email ausentes");
			throw new ResponseStatusException(
					HttpStatus.UNAUTHORIZED,
					"Credenciais inválidas: googleToken e email são obrigatórios"
			);
		}

		String email = request.getEmail().trim();
		log.info("Buscando usuário por email={} (login Google)", email);

		Optional<User> userOptional = userRepository.findByEmail(email);

		if (userOptional.isEmpty()) {
			log.error("Usuário não encontrado para email={}", email);
			throw new ResponseStatusException(
					HttpStatus.UNAUTHORIZED,
					"Usuário não encontrado para o email informado"
			);
		}

		User user = userOptional.get();
		String canonical = InstanciaNormalizer.canonicalize(user.getInstancia());
		log.info("Usuário encontrado após SELECT - email={}, instancia={}", user.getEmail(), canonical);
		return issueToken(user.getEmail(), canonical);
	}

	private AuthResponseDTO issueToken(String email, String instancia) {
		try {
			log.info("Gerando JWT da aplicação para email={} instancia={}", email, instancia);
			String token = jwtService.generateToken(email, instancia);
			log.info("JWT gerado com sucesso para email={}", email);
			return new AuthResponseDTO(token);
		} catch (Exception ex) {
			log.error("Erro ao gerar JWT para email={}: {}", email, ex.getMessage(), ex);
			throw new ResponseStatusException(
					HttpStatus.INTERNAL_SERVER_ERROR,
					"Erro ao gerar JWT: " + ex.getMessage()
			);
		}
	}
}
