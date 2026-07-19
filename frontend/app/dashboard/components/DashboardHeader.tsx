type DashboardHeaderProps = {
  title: string;
  description?: string;
};

export function DashboardHeader({ title, description }: DashboardHeaderProps) {
  return (
    <header className="mb-6 sm:mb-8">
      <h1 className="font-[family-name:var(--font-fraunces)] text-2xl font-semibold tracking-tight text-slate-900 sm:text-3xl lg:text-4xl">
        {title}
      </h1>
      {description ? (
        <p className="mt-2 max-w-2xl text-sm text-slate-500 sm:text-base">
          {description}
        </p>
      ) : null}
    </header>
  );
}
