"use client";

import { Suspense, type FormEvent, useEffect, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { Button, Divider, GoogleIcon, Input } from "@/components/ui";
import { ApiError } from "@/services/api";
import { toUserFacingAuthError } from "@/services/auth-errors";
import { canonicalizeInstancia } from "@/lib/instancia";

function LoginForm() {
  const router = useRouter();
  const searchParams = useSearchParams();

  const [email, setEmail] = useState<string>("");
  const [instancia, setInstancia] = useState<string>("");
  const [isLoading, setIsLoading] = useState<boolean>(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const oauthError = searchParams.get("error");
    if (oauthError) {
      setError(oauthError);
    }
  }, [searchParams]);

  async function handleSubmit(event: FormEvent<HTMLFormElement>): Promise<void> {
    event.preventDefault();
    setError(null);

    const trimmedEmail = email.trim();
    const trimmedInstancia = canonicalizeInstancia(instancia);

    if (!trimmedEmail || !trimmedInstancia) {
      setError("Informe e-mail e instância para continuar.");
      return;
    }

    setIsLoading(true);

    try {
      // BFF Next.js → backend POST /api/v1/auth/login/manual; JWT em cookie httpOnly
      const response = await fetch("/api/auth/login/manual", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          email: trimmedEmail,
          instancia: trimmedInstancia,
        }),
      });

      if (!response.ok) {
        const data: unknown = await response.json().catch(() => null);
        const message =
          typeof data === "object" &&
          data !== null &&
          "message" in data &&
          typeof (data as { message: unknown }).message === "string"
            ? (data as { message: string }).message
            : "Não foi possível autenticar.";

        throw new ApiError(message, response.status);
      }

      router.push("/dashboard");
      router.refresh();
    } catch (err) {
      setError(toUserFacingAuthError(err));
    } finally {
      setIsLoading(false);
    }
  }

  function handleGoogleLogin(): void {
    setError(null);
    setIsLoading(true);
    // Credenciais Google só no server (.env); OAuth em /api/auth/google
    window.location.href = "/api/auth/google";
  }

  return (
    <div className="flex flex-col gap-6">
      <Button
        variant="outline"
        onClick={handleGoogleLogin}
        disabled={isLoading}
        aria-label="Login com o Google"
      >
        <GoogleIcon />
        {isLoading ? "Autenticando..." : "Login com o Google"}
      </Button>

      <Divider label="ou" />

      <form onSubmit={handleSubmit} className="flex flex-col gap-4" noValidate>
        <Input
          id="email"
          label="E-mail"
          type="email"
          name="email"
          autoComplete="email"
          placeholder="seu.nome@empresa.com"
          value={email}
          onChange={(event) => setEmail(event.target.value)}
          disabled={isLoading}
          required
        />

        <Input
          id="instancia"
          label="Instância"
          type="text"
          name="instancia"
          autoComplete="organization"
          placeholder="ex.: minha-empresa"
          value={instancia}
          onChange={(event) => setInstancia(event.target.value)}
          disabled={isLoading}
          required
        />

        {error ? (
          <p
            role="alert"
            className="rounded-lg border border-red-200 bg-red-50 px-3.5 py-2.5 text-sm text-red-700"
          >
            {error}
          </p>
        ) : null}

        <Button
          type="submit"
          variant="primary"
          className="mt-2"
          disabled={isLoading}
        >
          {isLoading ? "Entrando..." : "Entrar"}
        </Button>
      </form>
    </div>
  );
}

export default function LoginPage() {
  return (
    <main className="flex min-h-screen">
      <aside className="relative hidden w-[46%] overflow-hidden bg-[var(--color-brand)] lg:flex lg:flex-col lg:justify-between lg:px-12 lg:py-14 xl:px-16">
        <div
          aria-hidden="true"
          className="pointer-events-none absolute inset-0 bg-[radial-gradient(ellipse_at_20%_20%,rgba(45,212,191,0.22),transparent_55%),radial-gradient(ellipse_at_80%_80%,rgba(14,165,233,0.16),transparent_50%)]"
        />
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -right-24 top-1/3 h-72 w-72 rounded-full border border-white/10"
        />
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -bottom-16 -left-10 h-56 w-56 rounded-full border border-white/10"
        />

        <div className="relative">
          <p className="text-sm font-medium tracking-[0.18em] text-teal-200/80 uppercase">
            Zennitex
          </p>
        </div>

        <div className="relative max-w-md">
          <h1 className="font-[family-name:var(--font-fraunces)] text-4xl leading-tight font-semibold tracking-tight text-white xl:text-5xl">
            Operações claras.
            <br />
            Decisões rápidas.
          </h1>
          <p className="mt-5 text-base leading-relaxed text-slate-300">
            Acesse o dashboard da sua instância e acompanhe tudo em um só lugar.
          </p>
        </div>

        <p className="relative text-sm text-slate-400">
          © {new Date().getFullYear()} Zennitex
        </p>
      </aside>

      <section className="flex flex-1 items-center justify-center bg-[var(--color-surface)] px-4 py-10 sm:px-10 sm:py-12">
        <div className="w-full max-w-[400px]">
          <div className="mb-8 sm:mb-10 lg:hidden">
            <p className="text-sm font-medium tracking-[0.18em] text-[var(--color-accent)] uppercase">
              Zennitex
            </p>
          </div>

          <header className="mb-6 sm:mb-8">
            <h2 className="font-[family-name:var(--font-fraunces)] text-2xl font-semibold tracking-tight text-[var(--color-text)] sm:text-3xl">
              Entrar na conta
            </h2>
            <p className="mt-2 text-sm text-[var(--color-text-secondary)]">
              Use o Google ou informe e-mail e instância.
            </p>
          </header>

          <Suspense
            fallback={
              <p className="text-sm text-[var(--color-text-secondary)]">
                Carregando...
              </p>
            }
          >
            <LoginForm />
          </Suspense>
        </div>
      </section>
    </main>
  );
}
