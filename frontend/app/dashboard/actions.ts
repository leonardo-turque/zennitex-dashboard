"use server";

import { cookies } from "next/headers";
import { ApiError, request } from "@/services/api";
import { AUTH_TOKEN_COOKIE } from "@/services/auth-storage";
import type { DashboardOverview, SessionInfo } from "./types";

function decodeJwtPayload(token: string): Record<string, unknown> | null {
  try {
    const parts = token.split(".");
    if (parts.length < 2 || !parts[1]) {
      return null;
    }

    const base64 = parts[1].replace(/-/g, "+").replace(/_/g, "/");
    const padded = base64.padEnd(base64.length + ((4 - (base64.length % 4)) % 4), "=");
    const json = Buffer.from(padded, "base64").toString("utf8");
    return JSON.parse(json) as Record<string, unknown>;
  } catch {
    return null;
  }
}

export async function getSessionFromCookie(): Promise<SessionInfo | null> {
  const cookieStore = await cookies();
  const token = cookieStore.get(AUTH_TOKEN_COOKIE)?.value;

  if (!token) {
    return null;
  }

  const payload = decodeJwtPayload(token);
  if (!payload) {
    return null;
  }

  const email = typeof payload.sub === "string" ? payload.sub : "";
  const instancia =
    typeof payload.instancia === "string" ? payload.instancia : "";

  if (!email && !instancia) {
    return null;
  }

  return { email, instancia };
}

/**
 * GET /api/v1/dashboard/overview no backend Java.
 * Autentica com Bearer a partir do cookie httpOnly zennitex_auth_token.
 */
export async function getDashboardOverview(): Promise<DashboardOverview | null> {
  try {
    const cookieStore = await cookies();
    const token = cookieStore.get(AUTH_TOKEN_COOKIE)?.value;

    if (!token) {
      console.error("[getDashboardOverview] Cookie de autenticação ausente");
      return null;
    }

    const data = await request<DashboardOverview>("/api/v1/dashboard/overview", {
      method: "GET",
      token,
    });

    return normalizeOverview(data);
  } catch (error) {
    if (error instanceof ApiError) {
      console.error("[getDashboardOverview] Falha na API", {
        status: error.status,
        message: error.message,
        body: error.body,
      });
    } else {
      console.error("[getDashboardOverview] Erro inesperado", error);
    }

    return null;
  }
}

function normalizeOverview(data: DashboardOverview): DashboardOverview {
  return {
    kpi: {
      totalMessages30d: Number(data.kpi?.totalMessages30d ?? 0),
      totalMessages7d: Number(data.kpi?.totalMessages7d ?? 0),
      totalMessages24h: Number(data.kpi?.totalMessages24h ?? 0),
      uniqueCustomers30d: Number(data.kpi?.uniqueCustomers30d ?? 0),
      uniqueCustomers7d: Number(data.kpi?.uniqueCustomers7d ?? 0),
      uniqueCustomers24h: Number(data.kpi?.uniqueCustomers24h ?? 0),
    },
    timeSeries30d: (data.timeSeries30d ?? []).map((point) => ({
      date: point.date,
      messages: Number(point.messages ?? 0),
      customers: Number(point.customers ?? 0),
    })),
    timeSeries7d: (data.timeSeries7d ?? []).map((point) => ({
      date: point.date,
      messages: Number(point.messages ?? 0),
      customers: Number(point.customers ?? 0),
    })),
    timeSeries24h: (data.timeSeries24h ?? []).map((point) => ({
      hour: point.hour,
      messages: Number(point.messages ?? 0),
      customers: Number(point.customers ?? 0),
    })),
    historicalFallback: Boolean(data.historicalFallback),
  };
}

