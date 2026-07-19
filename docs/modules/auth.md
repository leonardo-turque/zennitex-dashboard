# Módulo: Auth

## Fluxo

1. **Manual:** UI → `POST /api/auth/login/manual` (Next) → `POST /api/v1/auth/login/manual` (Java) → cookie JWT
2. **Google:** `/api/auth/google` → callback → `POST /api/v1/auth/login/google` → cookie JWT

## JWT

- Subject: e-mail
- Claim: `instancia`
- Cookie: `zennitex_auth_token` (httpOnly)

## Arquivos

- Backend: `auth/`, `security/`, `user/`
- Frontend: `app/login`, `app/api/auth/*`, `services/*`
