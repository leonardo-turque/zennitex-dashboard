package com.backend.dashboard.auth.exception;

import com.backend.dashboard.auth.dto.ErrorResponseDTO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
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

	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ResponseEntity<ErrorResponseDTO> handleMissingParam(
			MissingServletRequestParameterException ex,
			HttpServletRequest request
	) {
		String message = "Parâmetro obrigatório ausente: " + ex.getParameterName();
		log.warn("{} em {}", message, request.getRequestURI());
		return ResponseEntity
				.status(HttpStatus.BAD_REQUEST)
				.body(new ErrorResponseDTO(400, message, request.getRequestURI()));
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ErrorResponseDTO> handleMethodNotSupported(
			HttpRequestMethodNotSupportedException ex,
			HttpServletRequest request
	) {
		String message = "Método " + ex.getMethod() + " não suportado neste endpoint. "
				+ "Use GET ou POST com query/JSON (cpf, codigo, instancia).";
		log.warn("{} em {}", message, request.getRequestURI());
		return ResponseEntity
				.status(HttpStatus.METHOD_NOT_ALLOWED)
				.body(new ErrorResponseDTO(405, message, request.getRequestURI()));
	}

	@ExceptionHandler({
			MethodArgumentTypeMismatchException.class,
			HttpMessageNotReadableException.class
	})
	public ResponseEntity<ErrorResponseDTO> handleBadInput(
			Exception ex,
			HttpServletRequest request
	) {
		String message = "Requisição inválida: " + (ex.getMessage() != null ? ex.getMessage() : "payload malformado");
		log.warn("{} em {}", message, request.getRequestURI());
		return ResponseEntity
				.status(HttpStatus.BAD_REQUEST)
				.body(new ErrorResponseDTO(400, message, request.getRequestURI()));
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
