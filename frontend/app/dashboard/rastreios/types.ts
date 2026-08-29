export type Transportadora = "MELHOR_ENVIO" | "CORREIOS";

export type TrackingEvent = {
  codigo: string | null;
  descricao: string | null;
  detalhe: string | null;
  dataHora: string | null;
  local: string | null;
};

export type TrackingSnapshot = {
  status: string | null;
  statusLabel: string | null;
  trackingCode: string | null;
  trackingUrl: string | null;
  postedAt: string | null;
  deliveredAt: string | null;
  estimatedDelivery: string | null;
  events: TrackingEvent[];
  providerRawHint: string | null;
  aiInsight?: string | null;
  enrichmentSource?: string | null;
};

export type RastreioSummary = {
  id: string;
  cpf: string;
  clienteNome: string;
  transportadora: Transportadora | string;
  codigoRastreio: string;
  produtoNome: string;
  shareToken: string;
  sharePath: string;
  createdAt: string;
};

export type RastreioDetail = {
  pedido: RastreioSummary;
  tracking: TrackingSnapshot;
};

export type RastreioList = {
  items: RastreioSummary[];
};
