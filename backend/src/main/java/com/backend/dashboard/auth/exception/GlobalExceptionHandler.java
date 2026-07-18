package com.backend.dashboard.auth.exception;

import com.backend.dashboard.auth.dto.ErrorResponseDTO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(ResponseStatusException.class)
	public ResponseEntity<ErrorResponseDTO> handleResponseStatusException(
			ResponseStatusException ex,
			HttpServletRequest request
	) {
		int status = ex.getStatusCode().value();
		String message = ex.getReason() != null ? ex.getReason() : "Erro na requisição";

		log.error("Resposta de erro [{}] em {}: {}", status, request.getRequestURI(), message);

		return ResponseEntity
				.status(ex.getStatusCode())
				.body(new ErrorResponseDTO(status, message, request.getRequestURI()));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponseDTO> handleUnexpectedException(
			Exception ex,
			HttpServletRequest request
	) {
		log.error("Erro inesperado em {}: {}", request.getRequestURI(), ex.getMessage(), ex);

		return ResponseEntity
				.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(new ErrorResponseDTO(
						HttpStatus.INTERNAL_SERVER_ERROR.value(),
						"Erro interno ao processar a requisição: " + ex.getMessage(),
						request.getRequestURI()
				));
	}
}
