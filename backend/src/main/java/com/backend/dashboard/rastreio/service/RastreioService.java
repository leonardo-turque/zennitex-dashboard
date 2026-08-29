package com.backend.dashboard.rastreio.service;

import com.backend.dashboard.common.CpfNormalizer;
import com.backend.dashboard.common.InstanciaNormalizer;
import com.backend.dashboard.common.PublicParamResolver;
import com.backend.dashboard.rastreio.dto.TrackingDtos.CreateRastreioRequest;
import com.backend.dashboard.rastreio.dto.TrackingDtos.PublicPedidoItem;
import com.backend.dashboard.rastreio.dto.TrackingDtos.PublicRastreioByCpfResponse;
import com.backend.dashboard.rastreio.dto.TrackingDtos.RastreioDetail;
import com.backend.dashboard.rastreio.dto.TrackingDtos.RastreioListResponse;
import com.backend.dashboard.rastreio.dto.TrackingDtos.RastreioSummary;
import com.backend.dashboard.rastreio.dto.TrackingDtos.TrackingSnapshot;
import com.backend.dashboard.rastreio.model.RastreioPedido;
import com.backend.dashboard.rastreio.repository.RastreioPedidoRepository;
import com.backend.dashboard.rastreio.tracking.MelhorRastreioCarrierMatcher;
import com.backend.dashboard.rastreio.tracking.TrackingLookupService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class RastreioService {

	private final RastreioPedidoRepository repository;
	private final TrackingLookupService trackingLookupService;
	private final String publicAppBaseUrl;

	public RastreioService(
			RastreioPedidoRepository repository,
			TrackingLookupService trackingLookupService,
			@Value("${application.public-app-base-url:http://localhost:3000}") String publicAppBaseUrl
	) {
		this.repository = repository;
		this.trackingLookupService = trackingLookupService;
		this.publicAppBaseUrl = publicAppBaseUrl.replaceAll("/$", "");
	}

	@Transactional(readOnly = true)
	public RastreioListResponse list(String instancia) {
		List<RastreioSummary> items = repository.findByInstanciaOrderByCreatedAtDesc(instancia)
				.stream()
				.map(this::toSummary)
				.toList();
		return new RastreioListResponse(items);
	}

	@Transactional
	public RastreioSummary create(String instancia, CreateRastreioRequest request) {
		validateCreate(request);

		String cpf = CpfNormalizer.normalize(request.cpf());
		if (cpf.length() != 11) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CPF deve conter 11 dígitos");
		}

		String codigo = MelhorRastreioCarrierMatcher.normalize(request.codigoRastreio());
		if (!StringUtils.hasText(codigo)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "codigoRastreio é obrigatório");
		}

		RastreioPedido.Transportadora transportadora = resolveTransportadora(request.transportadora(), codigo);

		if (repository.existsByInstanciaAndCodigoRastreio(instancia, codigo)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe pedido com este código nesta instância");
		}

		RastreioPedido entity = RastreioPedido.builder()
				.instancia(instancia)
				.cpf(cpf)
				.clienteNome(request.clienteNome().trim())
				.transportadora(transportadora)
				.codigoRastreio(codigo)
				.produtoNome(request.produtoNome().trim())
				.build();

		RastreioPedido saved = repository.save(entity);
		log.info("Rastreio criado id={} instancia={} transportadora={} codigo={}",
				saved.getId(), instancia, transportadora, codigo);
		return toSummary(saved);
	}

	@Transactional
	public RastreioDetail detail(String instancia, UUID id) {
		RastreioPedido pedido = repository.findByIdAndInstancia(id, instancia)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado"));
		TrackingSnapshot tracking = fetchTracking(pedido);
		repository.save(pedido);
		return new RastreioDetail(toSummary(pedido), tracking);
	}

	@Transactional
	public void delete(String instancia, UUID id) {
		RastreioPedido pedido = repository.findByIdAndInstancia(id, instancia)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado"));
		repository.delete(pedido);
	}

	@Transactional(readOnly = true)
	public RastreioDetail publicByShareToken(String shareToken) {
		RastreioPedido pedido = repository.findByShareToken(shareToken)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rastreio não encontrado"));
		TrackingSnapshot tracking = fetchTrackingSafe(pedido);
		return new RastreioDetail(toSummary(pedido), tracking);
	}

	@Transactional(readOnly = true)
	public PublicRastreioByCpfResponse publicByCpfAndInstancia(String cpfRaw, String instanciaRaw) {
		PublicParamResolver.requireResolved(cpfRaw, "cpf");
		if (!StringUtils.hasText(cpfRaw)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "cpf é obrigatório");
		}
		String cpf = CpfNormalizer.normalize(cpfRaw);
		if (cpf.length() != 11) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"CPF inválido (recebido='" + truncate(cpfRaw) + "'). Envie 11 dígitos (string, não number)."
			);
		}

		String instancia = InstanciaNormalizer.canonicalize(
				StringUtils.hasText(instanciaRaw) ? instanciaRaw : "Clicars"
		);
		if (!StringUtils.hasText(instancia)) {
			instancia = "Clicars";
		}

		List<PublicPedidoItem> pedidos = repository.findByInstanciaAndCpfOrderByCreatedAtDesc(instancia, cpf)
				.stream()
				.map(pedido -> {
					TrackingSnapshot tracking = fetchTrackingSafe(pedido);
					RastreioSummary summary = toSummary(pedido);
					return new PublicPedidoItem(
							summary.id(),
							summary.clienteNome(),
							summary.transportadora(),
							summary.codigoRastreio(),
							summary.produtoNome(),
							summary.shareToken(),
							publicAppBaseUrl + summary.sharePath(),
							summary.sharePath(),
							tracking
					);
				})
				.toList();

		return new PublicRastreioByCpfResponse(cpf, instancia, pedidos);
	}

	private static String truncate(String raw) {
		if (raw == null) {
			return "";
		}
		String t = raw.trim();
		return t.length() > 80 ? t.substring(0, 80) + "…" : t;
	}

	/**
	 * Lookup ao vivo por código (n8n / IA). Não exige pedido cadastrado.
	 */
	@Transactional(readOnly = true)
	public TrackingSnapshot publicLookupByCodigo(String codigoRaw) {
		PublicParamResolver.requireResolved(codigoRaw, "codigo");
		String codigo = MelhorRastreioCarrierMatcher.normalize(codigoRaw);
		if (!StringUtils.hasText(codigo)) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"codigo é obrigatório. Envie ?codigo=... (GET) ou JSON {\"codigo\":\"...\"} (POST)."
			);
		}
		try {
			return trackingLookupService.lookupByCodigo(codigo);
		} catch (Exception ex) {
			log.warn("Lookup público falhou para {}: {}", codigo, ex.getMessage());
			String url = MelhorRastreioCarrierMatcher.publicUrl(codigo);
			return new TrackingSnapshot(
					"unavailable",
					ex.getMessage() != null ? ex.getMessage() : "Rastreio indisponível no momento",
					codigo,
					url,
					null,
					null,
					null,
					List.of(),
					"error"
			);
		}
	}

	/**
	 * Pedidos cadastrados na instância filtrados por código (opcional) — útil no n8n.
	 */
	@Transactional(readOnly = true)
	public PublicRastreioByCpfResponse publicByInstanciaAndCodigo(String instanciaRaw, String codigoRaw) {
		PublicParamResolver.requireResolved(instanciaRaw, "instancia");
		PublicParamResolver.requireResolved(codigoRaw, "codigo");
		if (!StringUtils.hasText(instanciaRaw)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "instancia é obrigatória");
		}
		String instancia = InstanciaNormalizer.canonicalize(instanciaRaw);
		if (!StringUtils.hasText(instancia)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "instancia é obrigatória");
		}
		String codigo = MelhorRastreioCarrierMatcher.normalize(codigoRaw);
		List<RastreioPedido> pedidos;
		if (StringUtils.hasText(codigo)) {
			pedidos = repository.findByInstanciaOrderByCreatedAtDesc(instancia).stream()
					.filter(p -> codigo.equalsIgnoreCase(p.getCodigoRastreio()))
					.toList();
		} else {
			pedidos = repository.findByInstanciaOrderByCreatedAtDesc(instancia);
		}
		List<PublicPedidoItem> items = pedidos.stream()
				.map(pedido -> {
					TrackingSnapshot tracking = fetchTrackingSafe(pedido);
					RastreioSummary summary = toSummary(pedido);
					return new PublicPedidoItem(
							summary.id(),
							summary.clienteNome(),
							summary.transportadora(),
							summary.codigoRastreio(),
							summary.produtoNome(),
							summary.shareToken(),
							publicAppBaseUrl + summary.sharePath(),
							summary.sharePath(),
							tracking
					);
				})
				.toList();
		return new PublicRastreioByCpfResponse(null, instancia, items);
	}

	private TrackingSnapshot fetchTracking(RastreioPedido pedido) {
		return trackingLookupService.lookupByCodigo(pedido.getCodigoRastreio());
	}

	private TrackingSnapshot fetchTrackingSafe(RastreioPedido pedido) {
		try {
			return fetchTracking(pedido);
		} catch (Exception ex) {
			log.warn("Tracking unavailable for {}: {}", pedido.getId(), ex.getMessage());
			String url = MelhorRastreioCarrierMatcher.publicUrl(pedido.getCodigoRastreio());
			return new TrackingSnapshot(
					"unavailable",
					ex.getMessage() != null ? ex.getMessage() : "Rastreio indisponível no momento",
					pedido.getCodigoRastreio(),
					url,
					null,
					null,
					null,
					List.of(),
					"error"
			);
		}
	}

	private RastreioSummary toSummary(RastreioPedido pedido) {
		String sharePath = "/r/" + pedido.getShareToken();
		return new RastreioSummary(
				pedido.getId().toString(),
				pedido.getCpf(),
				pedido.getClienteNome(),
				pedido.getTransportadora().name(),
				pedido.getCodigoRastreio(),
				pedido.getProdutoNome(),
				pedido.getShareToken(),
				sharePath,
				pedido.getCreatedAt()
		);
	}

	private static void validateCreate(CreateRastreioRequest request) {
		if (request == null
				|| !StringUtils.hasText(request.cpf())
				|| !StringUtils.hasText(request.clienteNome())
				|| !StringUtils.hasText(request.codigoRastreio())
				|| !StringUtils.hasText(request.produtoNome())) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"cpf, clienteNome, codigoRastreio e produtoNome são obrigatórios"
			);
		}
	}

	private static RastreioPedido.Transportadora resolveTransportadora(String raw, String codigo) {
		if (StringUtils.hasText(raw)) {
			try {
				return RastreioPedido.Transportadora.valueOf(raw.trim().toUpperCase());
			} catch (Exception ignored) {
				// fall through to auto-detect
			}
		}
		String carrier = MelhorRastreioCarrierMatcher.primaryCarrier(codigo);
		if ("correios".equalsIgnoreCase(carrier)) {
			return RastreioPedido.Transportadora.CORREIOS;
		}
		return RastreioPedido.Transportadora.MELHOR_ENVIO;
	}

}
