import { MessageSquare, Users } from "lucide-react";
import type { DashboardOverview } from "../types";
import { KpiCard } from "./KpiCard";

type KpiGridProps = {
  kpi: DashboardOverview["kpi"];
};

export function KpiGrid({ kpi }: KpiGridProps) {
  return (
    <section
      aria-label="Indicadores principais"
      className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-3"
    >
      <KpiCard
        label="Total de Mensagens (30 dias)"
        value={kpi.totalMessages30d}
        icon={MessageSquare}
      />
      <KpiCard
        label="Total de Mensagens (7 dias)"
        value={kpi.totalMessages7d}
        icon={MessageSquare}
      />
      <KpiCard
        label="Total de Mensagens (24 horas)"
        value={kpi.totalMessages24h}
        icon={MessageSquare}
      />
      <KpiCard
        label="Clientes Únicos (30 dias)"
        value={kpi.uniqueCustomers30d}
        icon={Users}
      />
      <KpiCard
        label="Clientes Únicos (7 dias)"
        value={kpi.uniqueCustomers7d}
        icon={Users}
      />
      <KpiCard
        label="Clientes Únicos (24 horas)"
        value={kpi.uniqueCustomers24h}
        icon={Users}
      />
    </section>
  );
}
