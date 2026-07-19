package com.backend.dashboard.rastreio.service;

import com.backend.dashboard.rastreio.dto.TrackingDtos.CreateRastreioRequest;
import com.backend.dashboard.rastreio.dto.TrackingDtos.PublicPedidoItem;
import com.backend.dashboard.rastreio.dto.TrackingDtos.PublicRastreioByCpfResponse;
import com.backend.dashboard.rastreio.dto.TrackingDtos.RastreioDetail;
import com.backend.dashboard.rastreio.dto.TrackingDtos.RastreioListResponse;
import com.backend.dashboard.rastreio.dto.TrackingDtos.RastreioSummary;
import com.backend.dashboard.rastreio.dto.TrackingDtos.TrackingSnapshot;
import com.backend.dashboard.rastreio.model.RastreioPedido;
import com.backend.dashboard.rastreio.repository.RastreioPedidoRepository;
import com.backend.dashboard.rastreio.tracking.TrackingProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class RastreioService {

	private final RastreioPedidoRepository repository;
	private final Map<RastreioPedido.Transportadora, TrackingProvider> providers;
	private final String publicAppBaseUrl;

	public RastreioService(
			RastreioPedidoRepository repository,
			List<TrackingProvider> trackingProviders,
			@Value("${application.public-app-base-url:http://localhost:3000}") String publicAppBaseUrl
	) {
		this.repository = repository;
		this.publicAppBaseUrl = publicAppBaseUrl.replaceAll("/$", "");
		this.providers = new EnumMap<>(RastreioPedido.Transportadora.class);
		for (TrackingProvider provider : trackingProviders) {
			this.providers.put(provider.supports(), provider);
		}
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

		String cpf = digitsOnly(request.cpf());
		if (cpf.length() != 11) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CPF deve conter 11 dígitos");
		}

		RastreioPedido.Transportadora transportadora = parseTransportadora(request.transportadora());
		String codigo = request.codigoRastreio().trim();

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

		if (transportadora == RastreioPedido.Transportadora.MELHOR_ENVIO && looksLikeUuid(codigo)) {
			entity.setProviderOrderId(codigo);
		}

		RastreioPedido saved = repository.save(entity);
		log.info("Rastreio criado id={} instancia={} transportadora={}", saved.getId(), instancia, transportadora);
		return toSummary(saved);
	}

	@Transactional
	public RastreioDetail detail(String instancia, UUID id) {
		RastreioPedido pedido = repository.findByIdAndInstancia(id, instancia)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado"));
		// Não falha a página se a API da transportadora estiver indisponível / sem match
		TrackingSnapshot tracking = fetchTrackingSafe(pedido);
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
		if (!StringUtils.hasText(cpfRaw) || !StringUtils.hasText(instanciaRaw)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "cpf e instancia são obrigatórios");
		}
		String cpf = digitsOnly(cpfRaw);
		String instancia = instanciaRaw.trim();
		if (cpf.length() != 11) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CPF inválido");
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

	private TrackingSnapshot fetchTracking(RastreioPedido pedido) {
		TrackingProvider provider = providers.get(pedido.getTransportadora());
		if (provider == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Transportadora não suportada");
		}
		return provider.fetch(pedido);
	}

	private TrackingSnapshot fetchTrackingSafe(RastreioPedido pedido) {
		try {
			return fetchTracking(pedido);
		} catch (ResponseStatusException ex) {
			log.warn("Tracking unavailable for {}: {}", pedido.getId(), ex.getReason());
			return new TrackingSnapshot(
					"unavailable",
					ex.getReason() != null ? ex.getReason() : "Rastreio indisponível no momento",
					pedido.getCodigoRastreio(),
					null,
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
				|| !StringUtils.hasText(request.transportadora())
				|| !StringUtils.hasText(request.codigoRastreio())
				|| !StringUtils.hasText(request.produtoNome())) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"cpf, clienteNome, transportadora, codigoRastreio e produtoNome são obrigatórios"
			);
		}
	}

	private static RastreioPedido.Transportadora parseTransportadora(String raw) {
		try {
			return RastreioPedido.Transportadora.valueOf(raw.trim().toUpperCase());
		} catch (Exception ex) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"transportadora deve ser MELHOR_ENVIO ou CORREIOS"
			);
		}
	}

	private static String digitsOnly(String raw) {
		return raw == null ? "" : raw.replaceAll("\\D", "");
	}

	private static boolean looksLikeUuid(String value) {
		try {
			UUID.fromString(value.trim());
			return true;
		} catch (Exception ex) {
			return false;
		}
	}
}
