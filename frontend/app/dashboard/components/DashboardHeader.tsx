type DashboardHeaderProps = {
  instancia: string;
};

export function DashboardHeader({ instancia }: DashboardHeaderProps) {
  const displayName = instancia.trim() || "Instância";

  return (
    <header className="mb-8">
      <div className="flex flex-col gap-2 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <p className="text-sm font-medium tracking-[0.18em] text-teal-600 uppercase">
            Zennitex
          </p>
          <h1 className="mt-2 font-[family-name:var(--font-fraunces)] text-3xl font-semibold tracking-tight text-slate-900 sm:text-4xl">
            Visão Geral
          </h1>
          <p className="mt-2 text-sm text-slate-500 sm:text-base">
            Métricas de atendimento da AI no WhatsApp
          </p>
        </div>
        <p className="text-sm font-medium text-slate-700">
          <span className="text-slate-400">Instância</span>{" "}
          <span className="rounded-lg bg-white px-3 py-1.5 shadow-sm ring-1 ring-slate-100">
            {displayName}
          </span>
        </p>
      </div>
    </header>
  );
}
