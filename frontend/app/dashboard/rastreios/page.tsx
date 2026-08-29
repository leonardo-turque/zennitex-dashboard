import { DashboardHeader } from "../components/DashboardHeader";
import { ErrorState } from "../components/ErrorState";
import { listRastreios } from "./actions";
import { RastreioAddForm } from "./components/RastreioAddForm";
import { RastreioListView } from "./components/RastreioListView";

export const dynamic = "force-dynamic";

export default async function RastreiosPage() {
  const data = await listRastreios();

  return (
    <div>
      <DashboardHeader
        title="Rastreios"
        description="Cadastre pelo código de rastreio. Consulta Melhor Rastreio (+ Firecrawl/AI quando configurado)."
      />

      <div className="space-y-6">
        <RastreioAddForm />
        {data === null ? (
          <ErrorState />
        ) : (
          <RastreioListView items={data.items ?? []} />
        )}
      </div>
    </div>
  );
}
