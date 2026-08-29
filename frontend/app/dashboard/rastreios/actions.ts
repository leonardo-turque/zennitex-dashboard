"use server";

import { revalidatePath } from "next/cache";
import { cookies } from "next/headers";
import { ApiError, request } from "@/services/api";
import { AUTH_TOKEN_COOKIE } from "@/services/auth-storage";
import type {
  RastreioDetail,
  RastreioList,
  RastreioSummary,
  Transportadora,
} from "./types";

async function authToken(): Promise<string | null> {
  const cookieStore = await cookies();
  return cookieStore.get(AUTH_TOKEN_COOKIE)?.value ?? null;
}

export async function listRastreios(): Promise<RastreioList | null> {
  try {
    const token = await authToken();
    if (!token) return null;
    return await request<RastreioList>("/api/v1/rastreios", {
      method: "GET",
      token,
    });
  } catch (error) {
    console.error("[listRastreios]", error);
    return null;
  }
}

export async function getRastreioDetail(
  id: string,
): Promise<RastreioDetail | null> {
  try {
    const token = await authToken();
    if (!token) return null;
    return await request<RastreioDetail>(`/api/v1/rastreios/${id}`, {
      method: "GET",
      token,
    });
  } catch (error) {
    console.error("[getRastreioDetail]", error);
    return null;
  }
}

export type ActionResult = { ok: boolean; message?: string; id?: string };

export async function createRastreio(input: {
  cpf: string;
  clienteNome: string;
  transportadora: Transportadora | string;
  codigoRastreio: string;
  produtoNome: string;
}): Promise<ActionResult> {
  try {
    const token = await authToken();
    if (!token) return { ok: false, message: "Sessão expirada." };

    const created = await request<RastreioSummary>("/api/v1/rastreios", {
      method: "POST",
      token,
      body: input,
    });

    revalidatePath("/dashboard/rastreios");
    return { ok: true, id: created.id };
  } catch (error) {
    if (error instanceof ApiError) {
      return { ok: false, message: error.message };
    }
    return { ok: false, message: "Não foi possível criar o pedido." };
  }
}

export async function deleteRastreio(id: string): Promise<ActionResult> {
  try {
    const token = await authToken();
    if (!token) return { ok: false, message: "Sessão expirada." };

    await request<void>(`/api/v1/rastreios/${id}`, {
      method: "DELETE",
      token,
    });

    revalidatePath("/dashboard/rastreios");
    return { ok: true };
  } catch (error) {
    if (error instanceof ApiError) {
      return { ok: false, message: error.message };
    }
    return { ok: false, message: "Não foi possível excluir." };
  }
}
