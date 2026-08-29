import { ExternalLink } from "lucide-react";

const API_BASE = (
  process.env.API_INTERNAL_URL?.trim() ||
  process.env.NEXT_PUBLIC_API_URL?.trim() ||
  "http://localhost:8080"
).replace(/\/$/, "");

type TrackingEvent = {
  codigo?: string | null;
  descricao?: string | null;
  detalhe?: string | null;
  dataHora?: string | null;
  local?: string | null;
};

type Detail = {
  pedido: {
    clienteNome: string;
    cpf: string;
    transportadora: string;
    codigoRastreio: string;
    produtoNome: string;
  };
  tracking: {
    status?: string | null;
    statusLabel?: string | null;
    trackingCode?: string | null;
    trackingUrl?: string | null;
    postedAt?: string | null;
    deliveredAt?: string | null;
    estimatedDelivery?: string | null;
    events?: TrackingEvent[];
    aiInsight?: string | null;
    enrichmentSource?: string | null;
  };
};

type PageProps = {
  params: Promise<{ token: string }>;
};

function formatCpf(cpf: string): string {
  const d = cpf.replace(/\D/g, "");
  if (d.length !== 11) return cpf;
  return `${d.slice(0, 3)}.${d.slice(3, 6)}.${d.slice(6, 9)}-${d.slice(9)}`;
}

function formatDate(value: string | null | undefined): string {
  if (!value) return "—";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return new Intl.DateTimeFormat("pt-BR", {
    dateStyle: "short",
    timeStyle: "short",
  }).format(date);
}

function carrierLabel(value: string): string {
  if (value === "MELHOR_ENVIO") return "Melhor Envio";
  if (value === "CORREIOS") return "Correios";
  return value;
}

async function loadDetail(token: string): Promise<Detail | null> {
  try {
    const response = await fetch(
      `${API_BASE}/api/v1/public/rastreios/share/${encodeURIComponent(token)}`,
      { next: { revalidate: 60 } },
    );
    if (!response.ok) return null;
    return (await response.json()) as Detail;
  } catch {
    return null;
  }
}

export default async function PublicRastreioPage({ params }: PageProps) {
  const { token } = await params;
  const detail = await loadDetail(token);

  if (!detail) {
    return (
      <main className="flex min-h-screen items-center justify-center bg-slate-50 px-4">
        <div className="max-w-md rounded-2xl border border-slate-100 bg-white p-8 text-center shadow-sm">
          <p className="text-sm font-medium tracking-[0.18em] text-teal-600 uppercase">
            Zennitex
          </p>
          <h1 className="mt-4 font-[family-name:var(--font-fraunces)] text-2xl font-semibold text-slate-900">
            Rastreio não encontrado
          </h1>
          <p className="mt-2 text-sm text-slate-500">
            O link pode ter expirado ou ser inválido.
          </p>
        </div>
      </main>
    );
  }

  const { pedido, tracking } = detail;

  return (
    <main className="min-h-screen bg-slate-50 px-4 py-8 sm:px-6 lg:px-8">
      <div className="mx-auto w-full max-w-3xl">
        <p className="text-sm font-medium tracking-[0.18em] text-teal-600 uppercase">
          Zennitex · Rastreio
        </p>
        <h1 className="mt-3 font-[family-name:var(--font-fraunces)] text-3xl font-semibold tracking-tight text-slate-900">
          {pedido.produtoNome}
        </h1>
        <p className="mt-2 text-slate-500">
          {pedido.clienteNome} · CPF {formatCpf(pedido.cpf)}
        </p>

        <section className="mt-8 rounded-2xl border border-slate-100 bg-white p-6 shadow-sm">
          <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <p className="text-xs tracking-wide text-slate-400 uppercase">
                Status atual
              </p>
              <p className="mt-1 text-xl font-semibold text-slate-900">
                {tracking.statusLabel || tracking.status || "—"}
              </p>
            </div>
            <p className="text-sm text-slate-500">
              {carrierLabel(pedido.transportadora)} · {pedido.codigoRastreio}
            </p>
          </div>

          {tracking.aiInsight ? (
            <div className="mt-5 rounded-xl border border-teal-100 bg-teal-50/70 px-4 py-3">
              <p className="text-xs font-medium tracking-wide text-teal-700 uppercase">
                Resumo
              </p>
              <p className="mt-1 whitespace-pre-wrap text-sm text-teal-950">
                {tracking.aiInsight}
              </p>
            </div>
          ) : null}

          <dl className="mt-6 grid grid-cols-1 gap-3 sm:grid-cols-3">
            <div className="rounded-xl bg-slate-50 px-4 py-3">
              <dt className="text-xs text-slate-400">Postagem</dt>
              <dd className="mt-1 text-sm font-medium">{formatDate(tracking.postedAt)}</dd>
            </div>
            <div className="rounded-xl bg-slate-50 px-4 py-3">
              <dt className="text-xs text-slate-400">Previsão</dt>
              <dd className="mt-1 text-sm font-medium">
                {formatDate(tracking.estimatedDelivery)}
              </dd>
            </div>
            <div className="rounded-xl bg-slate-50 px-4 py-3">
              <dt className="text-xs text-slate-400">Entrega</dt>
              <dd className="mt-1 text-sm font-medium">
                {formatDate(tracking.deliveredAt)}
              </dd>
            </div>
          </dl>

          {tracking.trackingUrl ? (
            <a
              href={tracking.trackingUrl}
              target="_blank"
              rel="noreferrer"
              className="mt-6 inline-flex min-h-11 items-center gap-2 text-sm font-medium text-teal-700 hover:underline"
            >
              <ExternalLink className="h-4 w-4" />
              Ver no site da transportadora
            </a>
          ) : null}

          <h2 className="mt-8 text-sm font-medium tracking-wide text-slate-400 uppercase">
            Histórico
          </h2>
          {(tracking.events ?? []).length === 0 ? (
            <p className="mt-3 text-sm text-slate-500">Sem eventos detalhados.</p>
          ) : (
            <ol className="mt-4 space-y-4">
              {tracking.events!.map((event, index) => (
                <li key={`${event.dataHora}-${index}`} className="flex gap-3">
                  <span className="mt-1.5 h-2.5 w-2.5 shrink-0 rounded-full bg-teal-500" />
                  <div>
                    <p className="font-medium text-slate-900">
                      {event.descricao || "Evento"}
                    </p>
                    {event.detalhe ? (
                      <p className="text-sm text-slate-500">{event.detalhe}</p>
                    ) : null}
                    <p className="mt-1 text-xs text-slate-400">
                      {formatDate(event.dataHora)}
                      {event.local ? ` · ${event.local}` : ""}
                    </p>
                  </div>
                </li>
              ))}
            </ol>
          )}
        </section>
      </div>
    </main>
  );
}
