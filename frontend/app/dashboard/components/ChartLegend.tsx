type ChartLegendProps = {
  className?: string;
};

export function ChartLegend({ className = "" }: ChartLegendProps) {
  return (
    <div className={`flex flex-wrap items-center gap-4 ${className}`}>
      <span className="inline-flex items-center gap-2 text-sm text-slate-500">
        <span className="h-2.5 w-2.5 rounded-full bg-teal-600" aria-hidden="true" />
        Mensagens
      </span>
      <span className="inline-flex items-center gap-2 text-sm text-slate-500">
        <span className="h-2.5 w-2.5 rounded-full bg-emerald-500" aria-hidden="true" />
        Clientes
      </span>
    </div>
  );
}
