import {
  getDashboardOverview,
} from "./actions";
import { DashboardHeader } from "./components/DashboardHeader";
import { EmptyState } from "./components/EmptyState";
import { ErrorState } from "./components/ErrorState";
import { HistoricalFallbackNotice } from "./components/HistoricalFallbackNotice";
import { KpiGrid } from "./components/KpiGrid";
import { OverviewChartCard } from "./components/OverviewChartCard";
import { isOverviewEmpty } from "./lib/overview";

export const dynamic = "force-dynamic";

export default async function DashboardPage() {
  const overview = await getDashboardOverview();
  const fallback = Boolean(overview?.historicalFallback);

  return (
    <div>
      <DashboardHeader
        title="Visão Geral"
        description="Métricas de atendimento da AI no WhatsApp"
      />

      {overview === null ? (
        <ErrorState />
      ) : isOverviewEmpty(overview) ? (
        <EmptyState />
      ) : (
        <div className="space-y-6">
          {fallback ? <HistoricalFallbackNotice /> : null}

          <KpiGrid kpi={overview.kpi} />

          <div className="min-w-0">
            <OverviewChartCard
              title={fallback ? "Histórico disponível (30 dias)" : "Últimos 30 Dias"}
              description={
                fallback
                  ? "Volume diário ancorado na última mensagem com data"
                  : "Volume diário de mensagens e clientes únicos"
              }
              heightClassName="h-64 sm:h-80"
              xKind="date"
              data={overview.timeSeries30d.map((point) => ({
                label: point.date,
                messages: point.messages,
                customers: point.customers,
              }))}
            />
          </div>

          <div className="grid min-w-0 grid-cols-1 gap-6 lg:grid-cols-2">
            <OverviewChartCard
              title={fallback ? "7 dias (histórico)" : "Últimos 7 Dias"}
              heightClassName="h-56 sm:h-64"
              xKind="date"
              data={overview.timeSeries7d.map((point) => ({
                label: point.date,
                messages: point.messages,
                customers: point.customers,
              }))}
            />
            <OverviewChartCard
              title={fallback ? "24 horas (histórico)" : "Últimas 24 Horas"}
              heightClassName="h-56 sm:h-64"
              xKind="hour"
              data={overview.timeSeries24h.map((point) => ({
                label: point.hour,
                messages: point.messages,
                customers: point.customers,
              }))}
            />
          </div>
        </div>
      )}
    </div>
  );
}
