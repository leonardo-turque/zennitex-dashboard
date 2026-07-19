package com.backend.dashboard.rastreio.tracking;

import com.backend.dashboard.rastreio.dto.TrackingDtos.TrackingSnapshot;
import com.backend.dashboard.rastreio.model.RastreioPedido;

public interface TrackingProvider {

	RastreioPedido.Transportadora supports();

	/**
	 * Resolve e consulta o rastreio. Pode preencher {@code providerOrderId} no pedido.
	 */
	TrackingSnapshot fetch(RastreioPedido pedido);
}
