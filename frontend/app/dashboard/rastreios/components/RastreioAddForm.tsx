"use client";

import { useRouter } from "next/navigation";
import { useState, useTransition, type FormEvent } from "react";
import { createRastreio } from "../actions";
import type { Transportadora } from "../types";

export function RastreioAddForm() {
  const router = useRouter();
  const [cpf, setCpf] = useState("");
  const [clienteNome, setClienteNome] = useState("");
  const [transportadora, setTransportadora] =
    useState<Transportadora | "AUTO">("AUTO");
  const [codigoRastreio, setCodigoRastreio] = useState("");
  const [produtoNome, setProdutoNome] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [pending, startTransition] = useTransition();

  function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);

    startTransition(async () => {
      const result = await createRastreio({
        cpf,
        clienteNome,
        transportadora: transportadora === "AUTO" ? "" : transportadora,
        codigoRastreio,
        produtoNome,
      });
      if (!result.ok) {
        setError(result.message ?? "Falha ao salvar.");
        return;
      }
      setCpf("");
      setClienteNome("");
      setCodigoRastreio("");
      setProdutoNome("");
      setTransportadora("AUTO");
      if (result.id) {
        router.push(`/dashboard/rastreios/${result.id}`);
      } else {
        router.refresh();
      }
    });
  }

  const fieldClass =
    "mt-1.5 w-full min-h-11 rounded-lg border border-slate-200 bg-white px-3 text-sm text-slate-900 outline-none transition focus:border-teal-500 focus:ring-2 focus:ring-teal-500/20";

  return (
    <form
      onSubmit={handleSubmit}
      className="rounded-2xl border border-slate-100 bg-white p-4 shadow-sm sm:p-6"
    >
      <h2 className="font-[family-name:var(--font-fraunces)] text-lg font-semibold text-slate-900">
        Novo pedido
      </h2>
      <p className="mt-1 text-sm text-slate-500">
        Informe o cliente e o código de rastreio. A consulta usa Melhor Rastreio
        (sem APIs Melhor Envio/Correios).
      </p>

      <div className="mt-5 grid grid-cols-1 gap-4 sm:grid-cols-2">
        <label className="block text-sm font-medium text-slate-700">
          CPF
          <input
            className={fieldClass}
            value={cpf}
            onChange={(e) => setCpf(e.target.value)}
            placeholder="000.000.000-00"
            inputMode="numeric"
            required
            disabled={pending}
          />
        </label>
        <label className="block text-sm font-medium text-slate-700">
          Nome do cliente
          <input
            className={fieldClass}
            value={clienteNome}
            onChange={(e) => setClienteNome(e.target.value)}
            required
            disabled={pending}
          />
        </label>
        <label className="block text-sm font-medium text-slate-700">
          Transportadora (opcional)
          <select
            className={fieldClass}
            value={transportadora}
            onChange={(e) =>
              setTransportadora(e.target.value as Transportadora | "AUTO")
            }
            disabled={pending}
          >
            <option value="AUTO">Detectar pelo código</option>
            <option value="MELHOR_ENVIO">Melhor Envio / outras</option>
            <option value="CORREIOS">Correios</option>
          </select>
        </label>
        <label className="block text-sm font-medium text-slate-700">
          Código de rastreio
          <input
            className={fieldClass}
            value={codigoRastreio}
            onChange={(e) => setCodigoRastreio(e.target.value)}
            placeholder="Ex.: AD707622508BR, BUS-…, LGI-…"
            required
            disabled={pending}
          />
        </label>
        <label className="block text-sm font-medium text-slate-700 sm:col-span-2">
          Nome do produto
          <input
            className={fieldClass}
            value={produtoNome}
            onChange={(e) => setProdutoNome(e.target.value)}
            required
            disabled={pending}
          />
        </label>
      </div>

      {error ? (
        <p className="mt-4 text-sm text-red-600" role="alert">
          {error}
        </p>
      ) : null}

      <button
        type="submit"
        disabled={pending}
        className="mt-5 inline-flex min-h-11 items-center justify-center rounded-lg bg-teal-600 px-5 text-sm font-medium text-white transition hover:bg-teal-700 disabled:opacity-60"
      >
        {pending ? "Salvando…" : "Cadastrar rastreio"}
      </button>
    </form>
  );
}
