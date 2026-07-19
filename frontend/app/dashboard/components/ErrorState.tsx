export function ErrorState() {
  return (
    <section
      role="alert"
      className="rounded-2xl border border-red-100 bg-white px-6 py-10 text-center shadow-sm"
    >
      <h2 className="font-[family-name:var(--font-fraunces)] text-xl font-semibold text-slate-900">
        Não foi possível carregar os dados
      </h2>
      <p className="mt-2 text-sm text-slate-500">
        Não foi possível carregar os dados. Tente novamente mais tarde.
      </p>
    </section>
  );
}
