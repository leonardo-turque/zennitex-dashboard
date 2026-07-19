import { NextResponse } from "next/server";
import { buildGoogleAuthorizationUrl } from "@/services/google-oauth.server";

export async function GET(): Promise<NextResponse> {
  try {
    const state = crypto.randomUUID();
    const authorizationUrl = buildGoogleAuthorizationUrl(state);

    const response = NextResponse.redirect(authorizationUrl);
    response.cookies.set("google_oauth_state", state, {
      httpOnly: true,
      secure: process.env.NODE_ENV === "production",
      sameSite: "lax",
      path: "/",
      maxAge: 60 * 10,
    });

    return response;
  } catch (error) {
    const message =
      error instanceof Error
        ? error.message
        : "Não foi possível iniciar o login com Google.";

    const appUrl =
      process.env.NEXT_PUBLIC_APP_URL?.replace(/\/$/, "") ??
      "http://localhost:3000";

    return NextResponse.redirect(
      `${appUrl}/login?error=${encodeURIComponent(message)}`,
    );
  }
}
