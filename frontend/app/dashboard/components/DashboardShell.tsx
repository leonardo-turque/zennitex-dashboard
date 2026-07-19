"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";

type DashboardShellProps = {
  instancia: string;
  children: React.ReactNode;
};

const NAV = [
  { href: "/dashboard", label: "Visão Geral", match: (path: string) => path === "/dashboard" },
  {
    href: "/dashboard/bloqueio",
    label: "Bloqueio de Atendimento",
    match: (path: string) => path.startsWith("/dashboard/bloqueio"),
  },
  {
    href: "/dashboard/rastreios",
    label: "Rastreios",
    match: (path: string) => path.startsWith("/dashboard/rastreios"),
  },
] as const;

export function DashboardShell({ instancia, children }: DashboardShellProps) {
  const pathname = usePathname();
  const displayName = instancia.trim() || "—";

  return (
    <div className="min-h-screen bg-slate-50">
      <header className="border-b border-slate-200/80 bg-white">
        <div className="mx-auto flex max-w-7xl flex-col gap-4 px-4 py-4 sm:px-6 lg:px-8">
          <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
            <div className="min-w-0">
              <p className="text-xs font-medium tracking-[0.18em] text-teal-600 uppercase sm:text-sm">
                Zennitex
              </p>
              <p className="mt-1 truncate text-sm text-slate-500">
                Painel de atendimento
              </p>
            </div>
            <p className="shrink-0 text-sm font-medium text-slate-700">
              <span className="text-slate-400">Instância</span>{" "}
              <span className="inline-block max-w-[14rem] truncate rounded-lg bg-slate-50 px-3 py-1.5 align-middle shadow-sm ring-1 ring-slate-100 sm:max-w-xs">
                {displayName}
              </span>
            </p>
          </div>

          <nav
            aria-label="Seções do painel"
            className="-mx-1 flex gap-1 overflow-x-auto px-1 pb-1 sm:gap-2"
          >
            {NAV.map((item) => {
              const active = item.match(pathname);
              return (
                <Link
                  key={item.href}
                  href={item.href}
                  className={`shrink-0 rounded-lg px-3.5 py-2 text-sm font-medium whitespace-nowrap transition-colors ${
                    active
                      ? "bg-teal-600 text-white shadow-sm"
                      : "text-slate-600 hover:bg-slate-100 hover:text-slate-900"
                  }`}
                >
                  {item.label}
                </Link>
              );
            })}
          </nav>
        </div>
      </header>

      <div className="mx-auto w-full max-w-7xl px-4 py-6 sm:px-6 sm:py-8 lg:px-8">
        {children}
      </div>
    </div>
  );
}
