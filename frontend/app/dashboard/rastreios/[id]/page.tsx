import Link from "next/link";
import { ArrowLeft, ExternalLink } from "lucide-react";
import { DashboardHeader } from "../../components/DashboardHeader";
import { ErrorState } from "../../components/ErrorState";
import { getRastreioDetail } from "../actions";
import { ShareLinkButton } from "./ShareLinkButton";

export const dynamic = "force-dynamic";

type PageProps = {
  params: Promise<{ id: string }>;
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
  if (value === "MELHOR_ENVIO") return "Melhor Envio / Melhor Rastreio";
  if (value === "CORREIOS") return "Correios";
  return value;
}

export default async function RastreioDetailPage({ params }: PageProps) {
  const { id } = await params;
  const detail = await getRastreioDetail(id);

  if (!detail) {
    return (
      <div>
        <Link
          href="/dashboard/rastreios"
          className="mb-4 inline-flex items-center gap-2 text-sm text-slate-500 hover:text-slate-800"
        >
          <ArrowLeft className="h-4 w-4" />
          Voltar
        </Link>
        <ErrorState />
      </div>
    );
  }

  const { pedido, tracking } = detail;

  return (
    <div>
      <Link
        href="/dashboard/rastreios"
        className="mb-4 inline-flex items-center gap-2 text-sm text-slate-500 hover:text-slate-800"
      >
        <ArrowLeft className="h-4 w-4" />
        Voltar aos rastreios
      </Link>

      <DashboardHeader
        title={pedido.produtoNome}
        description={`${pedido.clienteNome} · ${formatCpf(pedido.cpf)}`}
      />

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <section className="rounded-2xl border border-slate-100 bg-white p-5 shadow-sm lg:col-span-1">
          <h2 className="text-sm font-medium tracking-wide text-slate-400 uppercase">
            Cliente e pedido
          </h2>
          <dl className="mt-4 space-y-3 text-sm">
            <div>
              <dt className="text-slate-400">Cliente</dt>
              <dd className="font-medium text-slate-900">{pedido.clienteNome}</dd>
            </div>
            <div>
              <dt className="text-slate-400">CPF</dt>
              <dd className="font-medium text-slate-900 tabular-nums">
                {formatCpf(pedido.cpf)}
              </dd>
            </div>
            <div>
              <dt className="text-slate-400">Transportadora</dt>
              <dd className="font-medium text-slate-900">
                {carrierLabel(pedido.transportadora)}
              </dd>
            </div>
            <div>
              <dt className="text-slate-400">Código</dt>
              <dd className="break-all font-mono text-xs text-slate-700">
                {pedido.codigoRastreio}
              </dd>
            </div>
          </dl>

          <div className="mt-6 space-y-2">
            <ShareLinkButton sharePath={pedido.sharePath} />
            {tracking.trackingUrl ? (
              <a
                href={tracking.trackingUrl}
                target="_blank"
                rel="noreferrer"
                className="inline-flex min-h-11 w-full items-center justify-center gap-2 rounded-lg border border-slate-200 px-4 text-sm font-medium text-slate-700 transition hover:bg-slate-50"
              >
                <ExternalLink className="h-4 w-4" />
                Abrir no site da transportadora
              </a>
            ) : null}
          </div>
        </section>

        <section className="rounded-2xl border border-slate-100 bg-white p-5 shadow-sm lg:col-span-2">
          <div className="flex flex-col gap-2 sm:flex-row sm:items-end sm:justify-between">
            <div>
              <h2 className="font-[family-name:var(--font-fraunces)] text-xl font-semibold text-slate-900">
                Status do rastreio
              </h2>
              <p className="mt-1 text-sm text-slate-500">
                Atualizado via API {carrierLabel(pedido.transportadora)}
              </p>
            </div>
            <p
              className={
                tracking.status === "unavailable"
                  ? "rounded-lg bg-amber-50 px-3 py-1.5 text-sm font-medium text-amber-900"
                  : "rounded-lg bg-teal-50 px-3 py-1.5 text-sm font-medium text-teal-800"
              }
            >
              {tracking.status === "unavailable"
                ? "Indisponível na API"
                : tracking.statusLabel || tracking.status || "—"}
            </p>
          </div>

          {tracking.status === "unavailable" ? (
            <p className="mt-4 rounded-xl border border-amber-100 bg-amber-50/80 px-4 py-3 text-sm text-amber-950">
              {tracking.statusLabel ||
                "Não foi possível obter o status ao vivo na transportadora. O pedido cadastrado continua disponível."}
            </p>
          ) : null}

          <dl className="mt-5 grid grid-cols-1 gap-3 sm:grid-cols-3">
            <div className="rounded-xl bg-slate-50 px-4 py-3">
              <dt className="text-xs text-slate-400">Postagem</dt>
              <dd className="mt-1 text-sm font-medium text-slate-800">
                {formatDate(tracking.postedAt)}
              </dd>
            </div>
            <div className="rounded-xl bg-slate-50 px-4 py-3">
              <dt className="text-xs text-slate-400">Previsão</dt>
              <dd className="mt-1 text-sm font-medium text-slate-800">
                {formatDate(tracking.estimatedDelivery)}
              </dd>
            </div>
            <div className="rounded-xl bg-slate-50 px-4 py-3">
              <dt className="text-xs text-slate-400">Entrega</dt>
              <dd className="mt-1 text-sm font-medium text-slate-800">
                {formatDate(tracking.deliveredAt)}
              </dd>
            </div>
          </dl>

          <h3 className="mt-8 text-sm font-medium tracking-wide text-slate-400 uppercase">
            Eventos
          </h3>
          {(tracking.events ?? []).length === 0 ? (
            <p className="mt-3 text-sm text-slate-500">
              Nenhum evento detalhado retornado pela API.
            </p>
          ) : (
            <ol className="mt-4 space-y-4">
              {tracking.events.map((event, index) => (
                <li key={`${event.dataHora}-${index}`} className="flex gap-3">
                  <span className="mt-1.5 h-2.5 w-2.5 shrink-0 rounded-full bg-teal-500" />
                  <div className="min-w-0">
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
    </div>
  );
}
