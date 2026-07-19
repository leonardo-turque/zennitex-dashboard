"use client";

import { Trash2 } from "lucide-react";
import { useRouter } from "next/navigation";
import { useState, useTransition } from "react";
import { deleteBloqueio } from "../actions";
import type { BloqueioItem } from "../types";

type BloqueioListProps = {
  items: BloqueioItem[];
};

function formatTelefone(digits: string): string {
  if (digits.startsWith("55") && digits.length >= 12) {
    const rest = digits.slice(2);
    const ddd = rest.slice(0, 2);
    const local = rest.slice(2);
    if (local.length === 9) {
      return `+55 (${ddd}) ${local.slice(0, 5)}-${local.slice(5)}`;
    }
    if (local.length === 8) {
      return `+55 (${ddd}) ${local.slice(0, 4)}-${local.slice(4)}`;
    }
  }
  return `+${digits}`;
}

export function BloqueioListView({ items }: BloqueioListProps) {
  const router = useRouter();
  const [pendingId, setPendingId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [pending, startTransition] = useTransition();

  function handleDelete(telefone: string) {
    setError(null);
    if (
      !window.confirm(
        "Excluir este bloqueio? As variantes com e sem 9 serão removidas.",
      )
    ) {
      return;
    }

    setPendingId(telefone);
    startTransition(async () => {
      const result = await deleteBloqueio(telefone);
      setPendingId(null);
      if (!result.ok) {
        setError(result.message ?? "Falha ao excluir.");
        return;
      }
      router.refresh();
    });
  }

  if (items.length === 0) {
    return (
      <div className="rounded-2xl border border-dashed border-slate-200 bg-white px-6 py-14 text-center">
        <p className="font-[family-name:var(--font-fraunces)] text-lg font-semibold text-slate-900">
          Nenhum bloqueio
        </p>
        <p className="mt-2 text-sm text-slate-500">
          Adicione um telefone acima para impedir o atendimento automático.
        </p>
      </div>
    );
  }

  return (
    <div className="space-y-3">
      {error ? (
        <p className="text-sm text-red-600" role="alert">
          {error}
        </p>
      ) : null}

      {/* Mobile cards */}
      <ul className="space-y-3 md:hidden">
        {items.map((item) => {
          const busy = pending && pendingId === item.telefone;
          return (
            <li
              key={item.telefone}
              className="flex items-center justify-between gap-3 rounded-2xl border border-slate-100 bg-white p-4 shadow-sm"
            >
              <div className="min-w-0">
                <p className="truncate font-medium text-slate-900 tabular-nums">
                  {formatTelefone(item.telefone)}
                </p>
                <p className="mt-0.5 text-xs text-slate-400 tabular-nums">
                  {item.telefone}
                </p>
              </div>
              <button
                type="button"
                onClick={() => handleDelete(item.telefone)}
                disabled={busy}
                className="inline-flex min-h-11 min-w-11 items-center justify-center rounded-lg text-slate-500 transition hover:bg-red-50 hover:text-red-600 disabled:opacity-50"
                aria-label={`Excluir bloqueio ${item.telefone}`}
              >
                <Trash2 className="h-5 w-5" />
              </button>
            </li>
          );
        })}
      </ul>

      {/* Desktop table */}
      <div className="hidden overflow-x-auto rounded-2xl border border-slate-100 bg-white shadow-sm md:block">
        <table className="w-full min-w-[28rem] text-left text-sm">
          <thead className="border-b border-slate-100 bg-slate-50/80 text-xs tracking-wide text-slate-500 uppercase">
            <tr>
              <th className="px-5 py-3 font-medium">Telefone</th>
              <th className="px-5 py-3 font-medium">Instância</th>
              <th className="px-5 py-3 text-right font-medium">Ações</th>
            </tr>
          </thead>
          <tbody>
            {items.map((item) => {
              const busy = pending && pendingId === item.telefone;
              return (
                <tr
                  key={item.telefone}
                  className="border-b border-slate-50 last:border-0"
                >
                  <td className="px-5 py-3.5">
                    <p className="font-medium text-slate-900 tabular-nums">
                      {formatTelefone(item.telefone)}
                    </p>
                    <p className="text-xs text-slate-400 tabular-nums">
                      {item.telefone}
                    </p>
                  </td>
                  <td className="px-5 py-3.5 text-slate-600">{item.instancia}</td>
                  <td className="px-5 py-3.5 text-right">
                    <button
                      type="button"
                      onClick={() => handleDelete(item.telefone)}
                      disabled={busy}
                      className="inline-flex min-h-10 items-center gap-2 rounded-lg px-3 text-sm font-medium text-slate-600 transition hover:bg-red-50 hover:text-red-600 disabled:opacity-50"
                    >
                      <Trash2 className="h-4 w-4" />
                      {busy ? "Excluindo…" : "Excluir"}
                    </button>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </div>
  );
}
