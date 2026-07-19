"use client";

import Link from "next/link";
import { Package, Trash2 } from "lucide-react";
import { useRouter } from "next/navigation";
import { useState, useTransition } from "react";
import { deleteRastreio } from "../actions";
import type { RastreioSummary } from "../types";

type Props = { items: RastreioSummary[] };

function formatCpf(cpf: string): string {
  const d = cpf.replace(/\D/g, "");
  if (d.length !== 11) return cpf;
  return `${d.slice(0, 3)}.${d.slice(3, 6)}.${d.slice(6, 9)}-${d.slice(9)}`;
}

function carrierLabel(value: string): string {
  if (value === "MELHOR_ENVIO") return "Melhor Envio / Melhor Rastreio";
  if (value === "CORREIOS") return "Correios";
  return value;
}

export function RastreioListView({ items }: Props) {
  const router = useRouter();
  const [pendingId, setPendingId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [pending, startTransition] = useTransition();

  function handleDelete(id: string) {
    if (!window.confirm("Excluir este pedido de rastreio?")) return;
    setError(null);
    setPendingId(id);
    startTransition(async () => {
      const result = await deleteRastreio(id);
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
        <Package className="mx-auto h-8 w-8 text-slate-300" />
        <p className="mt-4 font-[family-name:var(--font-fraunces)] text-lg font-semibold text-slate-900">
          Nenhum rastreio
        </p>
        <p className="mt-2 text-sm text-slate-500">
          Cadastre o primeiro pedido acima.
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

      <ul className="space-y-3 md:hidden">
        {items.map((item) => (
          <li
            key={item.id}
            className="rounded-2xl border border-slate-100 bg-white p-4 shadow-sm"
          >
            <Link href={`/dashboard/rastreios/${item.id}`} className="block min-w-0">
              <p className="font-medium text-slate-900">{item.produtoNome}</p>
              <p className="mt-1 text-sm text-slate-500">
                {item.clienteNome} · {formatCpf(item.cpf)}
              </p>
              <p className="mt-1 text-xs text-slate-400">
                {carrierLabel(item.transportadora)} · {item.codigoRastreio}
              </p>
            </Link>
            <div className="mt-3 flex justify-end">
              <button
                type="button"
                onClick={() => handleDelete(item.id)}
                disabled={pending && pendingId === item.id}
                className="inline-flex min-h-10 items-center gap-2 rounded-lg px-3 text-sm text-slate-500 hover:bg-red-50 hover:text-red-600"
              >
                <Trash2 className="h-4 w-4" />
                Excluir
              </button>
            </div>
          </li>
        ))}
      </ul>

      <div className="hidden overflow-x-auto rounded-2xl border border-slate-100 bg-white shadow-sm md:block">
        <table className="w-full min-w-[40rem] text-left text-sm">
          <thead className="border-b border-slate-100 bg-slate-50/80 text-xs tracking-wide text-slate-500 uppercase">
            <tr>
              <th className="px-5 py-3 font-medium">Produto</th>
              <th className="px-5 py-3 font-medium">Cliente</th>
              <th className="px-5 py-3 font-medium">Transportadora</th>
              <th className="px-5 py-3 font-medium">Código</th>
              <th className="px-5 py-3 text-right font-medium">Ações</th>
            </tr>
          </thead>
          <tbody>
            {items.map((item) => (
              <tr key={item.id} className="border-b border-slate-50 last:border-0">
                <td className="px-5 py-3.5">
                  <Link
                    href={`/dashboard/rastreios/${item.id}`}
                    className="font-medium text-teal-700 hover:underline"
                  >
                    {item.produtoNome}
                  </Link>
                </td>
                <td className="px-5 py-3.5 text-slate-600">
                  <p>{item.clienteNome}</p>
                  <p className="text-xs text-slate-400">{formatCpf(item.cpf)}</p>
                </td>
                <td className="px-5 py-3.5 text-slate-600">
                  {carrierLabel(item.transportadora)}
                </td>
                <td className="px-5 py-3.5 font-mono text-xs text-slate-600">
                  {item.codigoRastreio}
                </td>
                <td className="px-5 py-3.5 text-right">
                  <button
                    type="button"
                    onClick={() => handleDelete(item.id)}
                    disabled={pending && pendingId === item.id}
                    className="inline-flex min-h-10 items-center gap-2 rounded-lg px-3 text-sm text-slate-600 hover:bg-red-50 hover:text-red-600"
                  >
                    <Trash2 className="h-4 w-4" />
                    Excluir
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
