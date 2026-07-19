import { ApiError } from "@/services/api";

/**
 * Mensagens curtas para a UI. O detalhe técnico fica só no console do server.
 */
export function toUserFacingAuthError(error: unknown): string {
  if (error instanceof ApiError) {
    const haystack = `${error.message} ${error.body}`.toLowerCase();

    if (
      error.status === 401 ||
      haystack.includes("não encontrado") ||
      haystack.includes("nao encontrado") ||
      haystack.includes("not found")
    ) {
      return "Usuário não encontrado";
    }

    if (error.status === 403) {
      return "Acesso negado";
    }

    if (error.status >= 500) {
      return "Serviço indisponível. Tente novamente.";
    }

    return "Não foi possível autenticar";
  }

  if (error instanceof TypeError) {
    return "Não foi possível conectar ao servidor";
  }

  return "Não foi possível autenticar";
}
