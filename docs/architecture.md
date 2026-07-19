# Arquitetura

Visão da plataforma **Zennitex Dashboard** (monorepo).

## Diagrama lógico

```mermaid
flowchart TB
  Browser["Browser"]
  Next["frontend Next.js :3000"]
  API["backend Spring Boot :8080"]
  PGApp["Postgres zennitex_dashboard"]
  PGHist["Postgres postgres DB"]
  Mongo["MongoDB"]
  ME["Melhor Envio API"]
  CR["Correios SRO"]

  Browser --> Next
  Browser -->|"/r/share + APIs públicas"| API
  Next -->|"BFF + Bearer JWT"| API
  API --> PGApp
  API --> PGHist
  API --> Mongo
  API --> ME
  API --> CR
```

## Camadas

| Camada | Pasta | Responsabilidade |
|--------|--------|------------------|
| Web | `frontend/` | UI, cookies httpOnly, BFF auth, páginas públicas de rastreio |
| API | `backend/` | JWT, regras de negócio, integrações externas |
| Infra | `infra/docker/` | Compose, imagens, env de deploy |
| Docs | `docs/` | Contratos, operação, módulos |

## Bounded contexts (backend)

```
com.backend.dashboard
├── auth/          # login manual + Google → JWT
├── user/          # entidade User (email + instancia)
├── security/      # JwtFilter, SecurityConfig, JwtPrincipal
├── dashboard/     # overview KPIs / séries (historico_mensagens)
├── bloqueio/      # bloqueio_atendimento (par BR com/sem 9)
├── rastreio/      # pedidos + providers Melhor Envio / Correios
└── config/        # datasources (primary + postgresJdbcTemplate)
```

## Dados

| Store | Uso |
|-------|-----|
| Postgres `zennitex_dashboard` | JPA: `users`, `rastreios` |
| Postgres `postgres` | JDBC: `historico_mensagens`, `bloqueio_atendimento` |
| MongoDB | Auth / usuários (conforme config atual) |

Tenant = claim JWT `instancia` (e parâmetro `instancia` nas rotas públicas de rastreio).

## Autenticação

1. Login → backend emite JWT (`sub` = email, claim `instancia`)
2. Next grava cookie httpOnly `zennitex_auth_token`
3. Server actions / BFF enviam `Authorization: Bearer`
4. Rotas públicas: `/api/v1/auth/**`, `/api/v1/public/**`

## Front (rotas)

| Rota | Auth | Módulo |
|------|------|--------|
| `/login` | público | auth |
| `/dashboard` | cookie | overview |
| `/dashboard/bloqueio` | cookie | bloqueio |
| `/dashboard/rastreios` | cookie | rastreios |
| `/dashboard/rastreios/[id]` | cookie | detalhe + API transportadora |
| `/r/[token]` | público | share de rastreio |

## Princípios

- Secrets só no backend / env de compose — nunca `NEXT_PUBLIC_*` com tokens
- Providers de rastreio atrás de interface `TrackingProvider`
- Contratos HTTP versionados em `/api/v1`
- Deploy via Docker multi-stage; bancos externos
