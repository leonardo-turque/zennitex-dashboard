export default function DashboardPage() {
  return (
    <main className="flex min-h-screen flex-col bg-[var(--color-surface)] px-6 py-12">
      <div className="mx-auto w-full max-w-3xl">
        <p className="text-sm font-medium tracking-[0.18em] text-[var(--color-accent)] uppercase">
          Zennitex
        </p>
        <h1 className="mt-3 font-[family-name:var(--font-fraunces)] text-3xl font-semibold tracking-tight text-[var(--color-text)]">
          Dashboard
        </h1>
        <p className="mt-2 text-sm text-[var(--color-text-secondary)]">
          Sessão autenticada. O conteúdo do painel será implementado em seguida.
        </p>
      </div>
    </main>
  );
}
