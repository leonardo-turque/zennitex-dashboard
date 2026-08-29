package com.backend.dashboard.rastreio.controller;

import com.backend.dashboard.common.PublicParamResolver;
import com.backend.dashboard.rastreio.dto.TrackingDtos.PublicByCpfBody;
import com.backend.dashboard.rastreio.dto.TrackingDtos.PublicLookupBody;
import com.backend.dashboard.rastreio.dto.TrackingDtos.PublicRastreioByCpfResponse;
import com.backend.dashboard.rastreio.dto.TrackingDtos.RastreioDetail;
import com.backend.dashboard.rastreio.dto.TrackingDtos.TrackingSnapshot;
import com.backend.dashboard.rastreio.service.RastreioService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * APIs abertas para página pública e integração n8n / agentes.
 * Aceita GET e POST (n8n AI Tool costuma usar POST) com query e/ou JSON body.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/public/rastreios")
@RequiredArgsConstructor
public class PublicRastreioController {

	private final RastreioService rastreioService;

	/**
	 * Todos os pedidos do CPF na instância + snapshot ao vivo.
	 * Ex.: {@code GET /api/v1/public/rastreios?cpf=12699794937&instancia=Clicars}
	 * Ex.: {@code POST /api/v1/public/rastreios} body {@code {"cpf":"...","instancia":"Clicars"}}
	 */
	@RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
	public ResponseEntity<PublicRastreioByCpfResponse> byCpfAndInstancia(
			@RequestParam(value = "cpf", required = false) String cpfQuery,
			@RequestParam(value = "documento", required = false) String documentoQuery,
			@RequestParam(value = "instancia", required = false) String instanciaQuery,
			@RequestBody(required = false) PublicByCpfBody body
	) {
		String cpf = PublicParamResolver.firstNonBlank(
				cpfQuery,
				documentoQuery,
				body != null ? body.cpf() : null,
				body != null ? body.documento() : null
		);
		String instancia = PublicParamResolver.firstNonBlank(
				instanciaQuery,
				body != null ? body.instancia() : null,
				"Clicars"
		);
		log.info("public/rastreios byCpf cpf={} instancia={}", cpf, instancia);
		return ResponseEntity.ok(rastreioService.publicByCpfAndInstancia(cpf, instancia));
	}

	/**
	 * Lookup ao vivo só pelo código (n8n / IA). Não precisa de cadastro prévio.
	 */
	@RequestMapping(path = {"/lookup", "/lookup/{codigo}"}, method = {RequestMethod.GET, RequestMethod.POST})
	public ResponseEntity<TrackingSnapshot> lookupByCodigo(
			@PathVariable(value = "codigo", required = false) String codigoPath,
			@RequestParam(value = "codigo", required = false) String codigoQuery,
			@RequestParam(value = "codigoRastreio", required = false) String codigoRastreioQuery,
			@RequestParam(value = "trackingCode", required = false) String trackingCodeQuery,
			@RequestParam(value = "code", required = false) String codeQuery,
			@RequestBody(required = false) PublicLookupBody body
	) {
		String codigo = PublicParamResolver.firstNonBlank(
				codigoPath,
				codigoQuery,
				codigoRastreioQuery,
				trackingCodeQuery,
				codeQuery,
				body != null ? body.codigo() : null,
				body != null ? body.codigoRastreio() : null,
				body != null ? body.trackingCode() : null,
				body != null ? body.code() : null
		);
		log.info("public/rastreios/lookup codigo={}", codigo);
		return ResponseEntity.ok(rastreioService.publicLookupByCodigo(codigo));
	}

	/**
	 * Pedidos cadastrados na instância (opcionalmente filtrados por código).
	 */
	@RequestMapping(path = "/by-instancia", method = {RequestMethod.GET, RequestMethod.POST})
	public ResponseEntity<PublicRastreioByCpfResponse> byInstancia(
			@RequestParam(value = "instancia", required = false) String instanciaQuery,
			@RequestParam(value = "codigo", required = false) String codigoQuery,
			@RequestParam(value = "codigoRastreio", required = false) String codigoRastreioQuery,
			@RequestBody(required = false) Map<String, Object> body
	) {
		String instancia = PublicParamResolver.firstNonBlank(
				instanciaQuery,
				stringField(body, "instancia")
		);
		String codigo = PublicParamResolver.firstNonBlank(
				codigoQuery,
				codigoRastreioQuery,
				stringField(body, "codigo"),
				stringField(body, "codigoRastreio"),
				stringField(body, "trackingCode"),
				stringField(body, "code")
		);
		log.info("public/rastreios/by-instancia instancia={} codigo={}",
				instancia, StringUtils.hasText(codigo) ? codigo : "-");
		return ResponseEntity.ok(rastreioService.publicByInstanciaAndCodigo(instancia, codigo));
	}

	@RequestMapping(path = "/share/{shareToken}", method = RequestMethod.GET)
	public ResponseEntity<RastreioDetail> byShareToken(@PathVariable("shareToken") String shareToken) {
		return ResponseEntity.ok(rastreioService.publicByShareToken(shareToken));
	}

	private static String stringField(Map<String, Object> body, String key) {
		if (body == null || !body.containsKey(key) || body.get(key) == null) {
			return null;
		}
		return String.valueOf(body.get(key));
	}
}
