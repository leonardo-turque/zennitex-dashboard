"use server";

import { revalidatePath } from "next/cache";
import { cookies } from "next/headers";
import { ApiError, request } from "@/services/api";
import { AUTH_TOKEN_COOKIE } from "@/services/auth-storage";
import type { BloqueioList } from "./types";

async function authToken(): Promise<string | null> {
  const cookieStore = await cookies();
  return cookieStore.get(AUTH_TOKEN_COOKIE)?.value ?? null;
}

export async function listBloqueios(): Promise<BloqueioList | null> {
  try {
    const token = await authToken();
    if (!token) {
      return null;
    }

    const data = await request<BloqueioList>("/api/v1/bloqueio", {
      method: "GET",
      token,
    });

    return {
      items: (data.items ?? []).map((item) => ({
        telefone: String(item.telefone),
        instancia: String(item.instancia ?? ""),
      })),
    };
  } catch (error) {
    console.error("[listBloqueios]", error);
    return null;
  }
}

export type BloqueioActionResult = {
  ok: boolean;
  message?: string;
};

export async function createBloqueio(
  telefone: string,
): Promise<BloqueioActionResult> {
  try {
    const token = await authToken();
    if (!token) {
      return { ok: false, message: "Sessão expirada. Faça login novamente." };
    }

    const trimmed = telefone.trim();
    if (!trimmed) {
      return { ok: false, message: "Informe um telefone válido." };
    }

    await request<BloqueioList>("/api/v1/bloqueio", {
      method: "POST",
      token,
      body: { telefone: trimmed },
    });

    revalidatePath("/dashboard/bloqueio");
    return { ok: true };
  } catch (error) {
    if (error instanceof ApiError) {
      return { ok: false, message: error.message };
    }
    return { ok: false, message: "Não foi possível criar o bloqueio." };
  }
}

export async function deleteBloqueio(
  telefone: string,
): Promise<BloqueioActionResult> {
  try {
    const token = await authToken();
    if (!token) {
      return { ok: false, message: "Sessão expirada. Faça login novamente." };
    }

    await request<void>(`/api/v1/bloqueio/${encodeURIComponent(telefone)}`, {
      method: "DELETE",
      token,
    });

    revalidatePath("/dashboard/bloqueio");
    return { ok: true };
  } catch (error) {
    if (error instanceof ApiError) {
      return { ok: false, message: error.message };
    }
    return { ok: false, message: "Não foi possível excluir o bloqueio." };
  }
}
