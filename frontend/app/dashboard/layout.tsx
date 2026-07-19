import { getSessionFromCookie } from "./actions";
import { DashboardShell } from "./components/DashboardShell";

export default async function DashboardLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  const session = await getSessionFromCookie();
  const instancia = session?.instancia?.trim() || "—";

  return <DashboardShell instancia={instancia}>{children}</DashboardShell>;
}
