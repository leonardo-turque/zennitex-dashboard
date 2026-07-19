export interface DashboardOverview {
  kpi: {
    totalMessages30d: number;
    totalMessages7d: number;
    totalMessages24h: number;
    uniqueCustomers30d: number;
    uniqueCustomers7d: number;
    uniqueCustomers24h: number;
  };
  timeSeries30d: Array<{ date: string; messages: number; customers: number }>;
  timeSeries7d: Array<{ date: string; messages: number; customers: number }>;
  timeSeries24h: Array<{ hour: string; messages: number; customers: number }>;
  /** true quando a API exibe histórico disponível (sem atividade nos últimos 30 dias). */
  historicalFallback?: boolean;
}

export type DailySeriesPoint = DashboardOverview["timeSeries30d"][number];
export type HourlySeriesPoint = DashboardOverview["timeSeries24h"][number];

export type SessionInfo = {
  email: string;
  instancia: string;
};
