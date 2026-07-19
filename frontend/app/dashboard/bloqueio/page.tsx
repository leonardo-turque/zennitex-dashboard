import { DashboardHeader } from "../components/DashboardHeader";
import { ErrorState } from "../components/ErrorState";
import { listBloqueios } from "./actions";
import { BloqueioAddForm } from "./components/BloqueioAddForm";
import { BloqueioListView } from "./components/BloqueioListView";

export const dynamic = "force-dynamic";

export default async function BloqueioPage() {
  const data = await listBloqueios();

  return (
    <div>
      <DashboardHeader
        title="Bloqueio de Atendimento"
        description="Gerencie números que não devem receber atendimento automático nesta instância."
      />

      <div className="space-y-6">
        <BloqueioAddForm />

        {data === null ? (
          <ErrorState />
        ) : (
          <BloqueioListView items={data.items} />
        )}
      </div>
    </div>
  );
}
