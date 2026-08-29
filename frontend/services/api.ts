/** Server (Docker): API_INTERNAL_URL=http://backend:8080. Browser: NEXT_PUBLIC_API_URL. */
const API_BASE_URL =
  process.env.API_INTERNAL_URL?.trim() ||
  process.env.NEXT_PUBLIC_API_URL?.trim() ||
  "http://localhost:8080";

/** Prefixo definitivo de todas as rotas da API Spring Boot. */
const API_PREFIX = "/api/v1";

export type AuthResponse = {
  token: string;
};

export type ManualLoginPayload = {
  email: string;
  instancia: string;
};

/** Body exacto esperado por POST /api/v1/auth/login/google. */
export type GoogleLoginPayload = {
  googleToken: string;
  email: string;
};

export class ApiError extends Error {
  readonly status: number;
  readonly body: string;

  constructor(message: string, status: number, body = "") {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.body = body;
  }
}

type RequestOptions = {
  method?: "GET" | "POST" | "PUT" | "PATCH" | "DELETE";
  body?: unknown;
  token?: string;
};

function toApiPath(path: string): string {
  if (path.startsWith(API_PREFIX)) {
    return path;
  }

  const normalized = path.startsWith("/") ? path : `/${path}`;
  return `${API_PREFIX}${normalized}`;
}

export async function request<T>(
  path: string,
  options: RequestOptions = {},
): Promise<T> {
  const { method = "GET", body, token } = options;

  const headers: HeadersInit = {
    Accept: "application/json",
  };

  if (body !== undefined) {
    headers["Content-Type"] = "application/json";
  }

  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const response = await fetch(`${API_BASE_URL}${toApiPath(path)}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });

  if (!response.ok) {
    const rawBody = await response.text();
    const message = extractErrorMessageFromBody(rawBody, response.statusText);
    throw new ApiError(message, response.status, rawBody);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return (await response.json()) as T;
}

function extractErrorMessageFromBody(
  rawBody: string,
  statusText: string,
): string {
  if (rawBody.trim().length > 0) {
    try {
      const data: unknown = JSON.parse(rawBody);

      if (typeof data === "object" && data !== null) {
        const record = data as Record<string, unknown>;

        if (typeof record.message === "string" && record.message.length > 0) {
          return record.message;
        }

        if (typeof record.detail === "string" && record.detail.length > 0) {
          return record.detail;
        }

        if (typeof record.title === "string" && record.title.length > 0) {
          return record.title;
        }

        if (typeof record.error === "string" && record.error.length > 0) {
          return record.error;
        }
      }
    } catch {
      // Body is plain text; use it as-is.
    }

    return rawBody;
  }

  return statusText || `HTTP error`;
}

/** POST /api/v1/auth/login/manual — { email, instancia } */
export async function loginManual(
  email: string,
  instancia: string,
): Promise<AuthResponse> {
  const payload: ManualLoginPayload = { email, instancia };
  return request<AuthResponse>("/api/v1/auth/login/manual", {
    method: "POST",
    body: payload,
  });
}

/**
 * POST /api/v1/auth/login/google — { googleToken, email }
 * Deve ser chamado apenas no server-side (Route Handlers).
 *
 * TEMP: sem tratamento genérico — loga status + body cru do Java e relança.
 */
export async function loginGoogle(
  googleToken: string,
  email: string,
): Promise<AuthResponse> {
  const payload: GoogleLoginPayload = { googleToken, email };
  const url = `${API_BASE_URL}${toApiPath("/api/v1/auth/login/google")}`;

  const response = await fetch(url, {
    method: "POST",
    headers: {
      Accept: "application/json",
      "Content-Type": "application/json",
    },
    body: JSON.stringify(payload),
  });

  const rawBody = await response.text();

  if (!response.ok) {
    console.error("[loginGoogle] Backend rejeitou POST /api/v1/auth/login/google", {
      url,
      status: response.status,
      statusText: response.statusText,
      body: rawBody,
      requestPayload: { email, googleTokenPreview: `${googleToken.slice(0, 24)}...` },
    });

    throw new ApiError(
      extractErrorMessageFromBody(rawBody, response.statusText),
      response.status,
      rawBody,
    );
  }

  if (!rawBody) {
    throw new ApiError("Backend retornou corpo vazio no login Google.", response.status);
  }

  return JSON.parse(rawBody) as AuthResponse;
}

export const api = {
  request,
  loginManual,
  loginGoogle,
  baseUrl: API_BASE_URL,
  prefix: API_PREFIX,
};
