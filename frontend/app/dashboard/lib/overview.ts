import type { DashboardOverview } from "../types";

export function isOverviewEmpty(data: DashboardOverview): boolean {
  const { kpi } = data;
  return (
    kpi.totalMessages30d === 0 &&
    kpi.totalMessages7d === 0 &&
    kpi.totalMessages24h === 0 &&
    kpi.uniqueCustomers30d === 0 &&
    kpi.uniqueCustomers7d === 0 &&
    kpi.uniqueCustomers24h === 0
  );
}
