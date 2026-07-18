import { ChartLegend } from "./ChartLegend";
import {
  MessagesAreaChart,
  type ChartSeriesPoint,
} from "./MessagesAreaChart";

type OverviewChartCardProps = {
  title: string;
  description?: string;
  data: ChartSeriesPoint[];
  heightClassName: string;
  xKind: "date" | "hour";
};

export function OverviewChartCard({
  title,
  description,
  data,
  heightClassName,
  xKind,
}: OverviewChartCardProps) {
  return (
    <section className="rounded-2xl border border-slate-100 bg-white p-6 shadow-sm">
      <div className="mb-6 flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
        <div>
          <h2 className="font-[family-name:var(--font-fraunces)] text-xl font-semibold tracking-tight text-slate-900">
            {title}
          </h2>
          {description ? (
            <p className="mt-1 text-sm text-slate-500">{description}</p>
          ) : null}
        </div>
        <ChartLegend />
      </div>
      <MessagesAreaChart
        data={data}
        heightClassName={heightClassName}
        xKind={xKind}
      />
    </section>
  );
}
