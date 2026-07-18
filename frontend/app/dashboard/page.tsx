import {
  getDashboardOverview,
  getSessionFromCookie,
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
  const [overview, session] = await Promise.all([
    getDashboardOverview(),
    getSessionFromCookie(),
  ]);

  const instancia = session?.instancia?.trim() || "—";
  const fallback = Boolean(overview?.historicalFallback);

  return (
    <main className="min-h-screen bg-slate-50 px-4 py-8 sm:px-6 lg:px-8">
      <div className="mx-auto w-full max-w-7xl">
        <DashboardHeader instancia={instancia} />

        {overview === null ? (
          <ErrorState />
        ) : isOverviewEmpty(overview) ? (
          <EmptyState />
        ) : (
          <div className="space-y-6">
            {fallback ? <HistoricalFallbackNotice /> : null}

            <KpiGrid kpi={overview.kpi} />

            <OverviewChartCard
              title={fallback ? "Histórico disponível (30 dias)" : "Últimos 30 Dias"}
              description={
                fallback
                  ? "Volume diário ancorado na última mensagem com data"
                  : "Volume diário de mensagens e clientes únicos"
              }
              heightClassName="h-80"
              xKind="date"
              data={overview.timeSeries30d.map((point) => ({
                label: point.date,
                messages: point.messages,
                customers: point.customers,
              }))}
            />

            <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
              <OverviewChartCard
                title={fallback ? "7 dias (histórico)" : "Últimos 7 Dias"}
                heightClassName="h-64"
                xKind="date"
                data={overview.timeSeries7d.map((point) => ({
                  label: point.date,
                  messages: point.messages,
                  customers: point.customers,
                }))}
              />
              <OverviewChartCard
                title={fallback ? "24 horas (histórico)" : "Últimas 24 Horas"}
                heightClassName="h-64"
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
    </main>
  );
}
