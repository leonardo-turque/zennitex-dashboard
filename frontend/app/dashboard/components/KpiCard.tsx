import type { LucideIcon } from "lucide-react";
import { formatCompactNumber } from "../lib/format";

type KpiCardProps = {
  label: string;
  value: number;
  icon: LucideIcon;
};

export function KpiCard({ label, value, icon: Icon }: KpiCardProps) {
  return (
    <article className="relative rounded-2xl border border-slate-100 bg-white p-6 shadow-sm">
      <Icon
        className="absolute top-5 right-5 h-5 w-5 text-teal-600"
        aria-hidden="true"
        strokeWidth={1.75}
      />
      <p className="pr-8 text-sm font-medium tracking-wide text-slate-500 uppercase">
        {label}
      </p>
      <p className="mt-3 font-[family-name:var(--font-fraunces)] text-3xl font-semibold tracking-tight text-slate-900">
        {formatCompactNumber(value)}
      </p>
    </article>
  );
}
