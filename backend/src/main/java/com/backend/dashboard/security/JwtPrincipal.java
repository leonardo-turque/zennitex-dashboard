package com.backend.dashboard.security;

/**
 * Principal autenticado via JWT: e-mail (subject) + instância (claim).
 */
public record JwtPrincipal(String email, String instancia) {
}
