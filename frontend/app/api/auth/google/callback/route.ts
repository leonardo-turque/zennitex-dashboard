import { NextRequest, NextResponse } from "next/server";
import { ApiError, loginGoogle } from "@/services/api";
import { toUserFacingAuthError } from "@/services/auth-errors";
import { AUTH_TOKEN_COOKIE } from "@/services/auth-storage";
import {
  exchangeGoogleCode,
  fetchGoogleUserInfo,
} from "@/services/google-oauth.server";

function appBaseUrl(): string {
  return (
    process.env.NEXT_PUBLIC_APP_URL?.replace(/\/$/, "") ??
    "http://localhost:3000"
  );
}

function redirectToLogin(message: string): NextResponse {
  return NextResponse.redirect(
    `${appBaseUrl()}/login?error=${encodeURIComponent(message)}`,
  );
}

export async function GET(request: NextRequest): Promise<NextResponse> {
  const { searchParams } = request.nextUrl;
  const code = searchParams.get("code");
  const state = searchParams.get("state");
  const oauthError = searchParams.get("error");
  const storedState = request.cookies.get("google_oauth_state")?.value;

  if (oauthError) {
    return redirectToLogin("Login com Google cancelado ou recusado.");
  }

  if (!code || !state || !storedState || state !== storedState) {
    return redirectToLogin("Estado OAuth inválido. Tente novamente.");
  }

  try {
    const googleTokens = await exchangeGoogleCode(code);
    const googleToken = googleTokens.id_token ?? googleTokens.access_token;

    if (!googleToken) {
      return redirectToLogin("Google não retornou um token válido.");
    }

    const userInfo = await fetchGoogleUserInfo(googleTokens.access_token);

    // Finaliza no backend: POST /api/v1/auth/login/google { googleToken, email }
    const { token } = await loginGoogle(googleToken, userInfo.email);

    const response = NextResponse.redirect(`${appBaseUrl()}/dashboard`);
    response.cookies.set(AUTH_TOKEN_COOKIE, token, {
      httpOnly: true,
      secure: process.env.NODE_ENV === "production",
      sameSite: "lax",
      path: "/",
      maxAge: 60 * 60 * 24,
    });
    response.cookies.set("google_oauth_state", "", {
      httpOnly: true,
      path: "/",
      maxAge: 0,
    });

    return response;
  } catch (error) {
    if (error instanceof ApiError) {
      console.error("[google/callback] POST /api/v1/auth/login/google falhou", {
        status: error.status,
        message: error.message,
        body: error.body,
      });
    } else {
      console.error("[google/callback] Erro inesperado no fluxo Google", error);
    }

    return redirectToLogin(toUserFacingAuthError(error));
  }
}
