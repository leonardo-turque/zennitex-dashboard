"use client";

import {
  Area,
  AreaChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { formatChartDate, formatChartHour, formatCompactNumber } from "../lib/format";

export type ChartSeriesPoint = {
  label: string;
  messages: number;
  customers: number;
};

type MessagesAreaChartProps = {
  data: ChartSeriesPoint[];
  heightClassName: string;
  xKind: "date" | "hour";
};

const MESSAGES_COLOR = "#0d9488";
const CUSTOMERS_COLOR = "#10b981";
const GRID_COLOR = "#f1f5f9";

type TooltipEntry = {
  dataKey?: string | number;
  name?: string;
  value?: number | string;
  color?: string;
};

type ChartTooltipProps = {
  active?: boolean;
  label?: string | number;
  payload?: ReadonlyArray<TooltipEntry>;
};

function ChartTooltip({ active, payload, label }: ChartTooltipProps) {
  if (!active || !payload?.length) {
    return null;
  }

  return (
    <div className="rounded-xl border border-slate-100 bg-white px-3.5 py-2.5 shadow-md">
      <p className="mb-2 text-xs font-medium tracking-wide text-slate-500 uppercase">
        {String(label ?? "")}
      </p>
      <ul className="space-y-1.5">
        {payload.map((entry) => (
          <li
            key={String(entry.dataKey)}
            className="flex items-center justify-between gap-6 text-sm text-slate-700"
          >
            <span className="inline-flex items-center gap-2">
              <span
                className="h-2 w-2 rounded-full"
                style={{ backgroundColor: String(entry.color ?? "#94a3b8") }}
                aria-hidden="true"
              />
              {entry.name}
            </span>
            <span className="font-semibold text-slate-900">
              {formatCompactNumber(Number(entry.value ?? 0))}
            </span>
          </li>
        ))}
      </ul>
    </div>
  );
}

export function MessagesAreaChart({
  data,
  heightClassName,
  xKind,
}: MessagesAreaChartProps) {
  const tickFormatter = xKind === "date" ? formatChartDate : formatChartHour;

  return (
    <div className={`w-full min-w-0 ${heightClassName}`}>
      <ResponsiveContainer width="100%" height="100%">
        <AreaChart
          data={data}
          margin={{ top: 8, right: 8, left: 0, bottom: 0 }}
        >
          <defs>
            <linearGradient id="fillMessages" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor={MESSAGES_COLOR} stopOpacity={0.1} />
              <stop offset="100%" stopColor={MESSAGES_COLOR} stopOpacity={0} />
            </linearGradient>
            <linearGradient id="fillCustomers" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor={CUSTOMERS_COLOR} stopOpacity={0.05} />
              <stop offset="100%" stopColor={CUSTOMERS_COLOR} stopOpacity={0} />
            </linearGradient>
          </defs>
          <CartesianGrid
            vertical={false}
            stroke={GRID_COLOR}
            strokeDasharray="4 4"
          />
          <XAxis
            dataKey="label"
            tickFormatter={tickFormatter}
            tickLine={false}
            axisLine={false}
            tick={{ fill: "#94a3b8", fontSize: 12 }}
            dy={8}
            minTickGap={24}
          />
          <YAxis
            allowDecimals={false}
            tickLine={false}
            axisLine={false}
            tick={{ fill: "#94a3b8", fontSize: 12 }}
            width={40}
            tickFormatter={(value: number) => formatCompactNumber(value)}
          />
          <Tooltip
            content={<ChartTooltip />}
            cursor={{ stroke: "#e2e8f0", strokeWidth: 1 }}
          />
          <Area
            type="monotone"
            dataKey="messages"
            name="Mensagens"
            stroke={MESSAGES_COLOR}
            strokeWidth={2}
            fill="url(#fillMessages)"
            dot={false}
            activeDot={{ r: 4, strokeWidth: 0 }}
          />
          <Area
            type="monotone"
            dataKey="customers"
            name="Clientes"
            stroke={CUSTOMERS_COLOR}
            strokeWidth={2}
            fill="url(#fillCustomers)"
            dot={false}
            activeDot={{ r: 4, strokeWidth: 0 }}
          />
        </AreaChart>
      </ResponsiveContainer>
    </div>
  );
}
