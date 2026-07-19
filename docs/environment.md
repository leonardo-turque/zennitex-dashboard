# Variáveis de ambiente

Separação obrigatória: **front** e **back** não compartilham o mesmo arquivo de secrets.

## Frontend (`frontend/.env`)

| Variável | Público? | Descrição |
|----------|----------|-----------|
| `NEXT_PUBLIC_API_URL` | sim | Base da API Spring (browser + server) |
| `NEXT_PUBLIC_APP_URL` | sim | URL do app (OAuth redirect) |
| `GOOGLE_CLIENT_ID` | não* | OAuth Google (server routes) |
| `GOOGLE_CLIENT_SECRET` | **nunca** | Só em Route Handlers |

\* Não use prefixo `NEXT_PUBLIC_` no secret do Google.

Exemplo versionado: [`frontend/.env.example`](../frontend/.env.example)

## Backend (`application-local.yaml` ou env do processo / Docker)

| Variável | Descrição |
|----------|-----------|
| `JWT_SECRET_KEY` | HMAC Base64 ≥ 256 bits |
| `JWT_EXPIRATION` | ms (default 86400000) |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | Postgres app |
| `POSTGRES_HISTORICO_URL` | Postgres histórico/bloqueio |
| `MONGO_*` | MongoDB |
| `PUBLIC_APP_BASE_URL` | Base dos links `/r/...` |
| `MELHOR_ENVIO_ACCESS_TOKEN` | OAuth Melhor Envio |
| `MELHOR_ENVIO_USER_AGENT` | App + e-mail (obrigatório pela API) |
| `MELHOR_ENVIO_BASE_URL` | Prod ou sandbox |
| `CORREIOS_USUARIO` / `CORREIOS_CODIGO_ACESSO` | CWS (opcional) |
| `SPRING_PROFILES_ACTIVE` | `local` (dev) / `prod` (Docker) |

Exemplo local: [`backend/src/main/resources/application-local.yaml.example`](../backend/src/main/resources/application-local.yaml.example)

Exemplo Docker: [`infra/docker/.env.example`](../infra/docker/.env.example)

## Onde NÃO colocar

| Item | Front | Back |
|------|-------|------|
| Token Melhor Envio | não | sim |
| Credenciais Correios | não | sim |
| JWT secret | não | sim |
| Senhas de banco | não | sim |
| Google Client Secret | server-only | n/a |

## Profile local vs prod

- **local:** `application-local.yaml` (gitignored) + `spring.profiles.default=local`
- **prod / Docker:** `SPRING_PROFILES_ACTIVE=prod` + variáveis de ambiente (sem arquivo local)
