"use client";

import { useRouter } from "next/navigation";
import { useState, useTransition, type FormEvent } from "react";
import PhoneInput, { isValidPhoneNumber } from "react-phone-number-input";
import flags from "react-phone-number-input/flags";
import "react-phone-number-input/style.css";
import { createBloqueio } from "../actions";

export function BloqueioAddForm() {
  const router = useRouter();
  const [value, setValue] = useState<string | undefined>();
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [pending, startTransition] = useTransition();

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);
    setSuccess(null);

    if (!value || !isValidPhoneNumber(value)) {
      setError("Informe um telefone válido com DDI e DDD.");
      return;
    }

    startTransition(async () => {
      const result = await createBloqueio(value);
      if (!result.ok) {
        setError(result.message ?? "Falha ao adicionar bloqueio.");
        return;
      }
      setValue(undefined);
      setSuccess("Bloqueio adicionado (variantes com e sem 9, quando BR).");
      router.refresh();
    });
  }

  return (
    <form
      onSubmit={handleSubmit}
      className="rounded-2xl border border-slate-100 bg-white p-4 shadow-sm sm:p-6"
    >
      <h2 className="font-[family-name:var(--font-fraunces)] text-lg font-semibold text-slate-900">
        Adicionar bloqueio
      </h2>
      <p className="mt-1 text-sm text-slate-500">
        Selecione o país e informe o número. Para o Brasil, o sistema grava as
        versões com e sem o 9 adicional.
      </p>

      <div className="mt-4 flex flex-col gap-3 sm:flex-row sm:items-stretch">
        <div className="phone-field min-w-0 flex-1">
          <PhoneInput
            international
            defaultCountry="BR"
            flags={flags}
            value={value}
            onChange={setValue}
            disabled={pending}
            className="PhoneInput"
            numberInputProps={{
              className:
                "w-full min-h-11 rounded-r-lg border-0 bg-transparent px-3 text-sm text-slate-900 outline-none placeholder:text-slate-400",
              placeholder: "Número de telefone",
            }}
          />
        </div>
        <button
          type="submit"
          disabled={pending}
          className="inline-flex min-h-11 shrink-0 items-center justify-center rounded-lg bg-teal-600 px-5 text-sm font-medium text-white transition hover:bg-teal-700 disabled:opacity-60"
        >
          {pending ? "Salvando…" : "Bloquear"}
        </button>
      </div>

      {error ? (
        <p className="mt-3 text-sm text-red-600" role="alert">
          {error}
        </p>
      ) : null}
      {success ? (
        <p className="mt-3 text-sm text-teal-700" role="status">
          {success}
        </p>
      ) : null}
    </form>
  );
}
