import { Inbox } from "lucide-react";

export function EmptyState() {
  return (
    <section className="flex flex-col items-center justify-center rounded-2xl border border-dashed border-slate-200 bg-white px-6 py-16 text-center shadow-sm">
      <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-slate-50 text-slate-400">
        <Inbox className="h-7 w-7" aria-hidden="true" strokeWidth={1.5} />
      </div>
      <h2 className="mt-5 font-[family-name:var(--font-fraunces)] text-xl font-semibold text-slate-900">
        Sem atividade recente
      </h2>
      <p className="mt-2 max-w-md text-sm text-slate-500">
        Nenhuma mensagem encontrada nos últimos 30 dias.
      </p>
    </section>
  );
}
