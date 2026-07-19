export function HistoricalFallbackNotice() {
  return (
    <div
      role="status"
      className="mb-6 rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900"
    >
      Sem atividade nos últimos 30 dias. Exibindo o histórico disponível desta
      instância (incluindo mensagens sem data).
    </div>
  );
}
