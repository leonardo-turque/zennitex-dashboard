import { DashboardSkeleton } from "./components/DashboardSkeleton";

export default function DashboardLoading() {
  return (
    <main className="min-h-screen bg-slate-50 px-4 py-8 sm:px-6 lg:px-8">
      <div className="mx-auto w-full max-w-7xl">
        <DashboardSkeleton />
      </div>
    </main>
  );
}
