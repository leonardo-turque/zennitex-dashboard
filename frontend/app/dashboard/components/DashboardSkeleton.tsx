export function DashboardSkeleton() {
  return (
    <div className="animate-pulse space-y-6">
      <div className="space-y-3">
        <div className="h-3 w-24 rounded bg-slate-200" />
        <div className="h-9 w-56 rounded bg-slate-200" />
        <div className="h-4 w-80 max-w-full rounded bg-slate-200" />
      </div>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-3">
        {Array.from({ length: 6 }).map((_, index) => (
          <div
            key={index}
            className="h-28 rounded-2xl border border-slate-100 bg-white p-6 shadow-sm"
          >
            <div className="h-3 w-40 rounded bg-slate-100" />
            <div className="mt-5 h-8 w-24 rounded bg-slate-100" />
          </div>
        ))}
      </div>

      <div className="h-80 rounded-2xl border border-slate-100 bg-white p-6 shadow-sm">
        <div className="mb-6 h-5 w-48 rounded bg-slate-100" />
        <div className="h-56 rounded-xl bg-slate-50" />
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="h-72 rounded-2xl border border-slate-100 bg-white p-6 shadow-sm">
          <div className="mb-6 h-5 w-36 rounded bg-slate-100" />
          <div className="h-48 rounded-xl bg-slate-50" />
        </div>
        <div className="h-72 rounded-2xl border border-slate-100 bg-white p-6 shadow-sm">
          <div className="mb-6 h-5 w-40 rounded bg-slate-100" />
          <div className="h-48 rounded-xl bg-slate-50" />
        </div>
      </div>
    </div>
  );
}
