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
    <section className="min-w-0 rounded-2xl border border-slate-100 bg-white p-4 shadow-sm sm:p-6">
      <div className="mb-4 flex flex-col gap-3 sm:mb-6 sm:flex-row sm:items-start sm:justify-between">
        <div className="min-w-0">
          <h2 className="font-[family-name:var(--font-fraunces)] text-lg font-semibold tracking-tight text-slate-900 sm:text-xl">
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
