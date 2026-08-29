import { NextRequest, NextResponse } from "next/server";
import { ApiError, loginManual } from "@/services/api";
import { AUTH_TOKEN_COOKIE } from "@/services/auth-storage";
import { canonicalizeInstancia } from "@/lib/instancia";

type ManualLoginBody = {
  email?: string;
  instancia?: string;
};

export async function POST(request: NextRequest): Promise<NextResponse> {
  let body: ManualLoginBody;

  try {
    body = (await request.json()) as ManualLoginBody;
  } catch {
    return NextResponse.json(
      { message: "Corpo da requisição inválido." },
      { status: 400 },
    );
  }

  const email = body.email?.trim() ?? "";
  const instancia = canonicalizeInstancia(body.instancia ?? "");

  if (!email || !instancia) {
    return NextResponse.json(
      { message: "Informe e-mail e instância." },
      { status: 400 },
    );
  }

  try {
    // Proxy server-side → backend POST /api/v1/auth/login/manual
    const { token } = await loginManual(email, instancia);

    const response = NextResponse.json({ ok: true });
    response.cookies.set(AUTH_TOKEN_COOKIE, token, {
      httpOnly: true,
      secure: process.env.NODE_ENV === "production",
      sameSite: "lax",
      path: "/",
      maxAge: 60 * 60 * 24,
    });

    return response;
  } catch (error) {
    if (error instanceof ApiError) {
      return NextResponse.json(
        { message: error.message },
        { status: error.status },
      );
    }

    return NextResponse.json(
      { message: "Não foi possível autenticar." },
      { status: 500 },
    );
  }
}
