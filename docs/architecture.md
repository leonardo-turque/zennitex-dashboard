# Arquitetura

```mermaid
flowchart LR
  Web["Next.js frontend"] --> API["Spring Boot API"]
  n8n["n8n / IA"] --> PublicAPI["/api/v1/public/rastreios/*"]
  PublicAPI --> API
  API --> PGApp["Postgres zennitex_dashboard"]
  API --> PGHist["Postgres historico"]
  API --> MR["Melhor Rastreio GraphQL"]
  API --> OR["OpenRouter AI"]
```

## Componentes

| Peça | Path | Papel |
|------|------|-------|
| Web | `frontend/` | Dashboard + página pública `/r/[token]` |
| API | `backend/` | Auth JWT, bloqueio, rastreios, overview |
| Postgres app | externo | `users`, `rastreios` |
| Postgres histórico | externo | `historico_mensagens`, `bloqueio_atendimento` |

## Pacotes Java

```
auth/        # login manual / Google → JWT
dashboard/   # overview KPIs (historico_mensagens)
bloqueio/    # bloqueio de atendimento
rastreio/    # CRUD + Melhor Rastreio + AI
security/    # JWT filter
user/        # usuários
```

## Segurança

- Rotas autenticadas: JWT cookie / Bearer
- Públicas: `/api/v1/auth/**`, `/api/v1/public/**`, `/actuator/health`

## Front

| Rota | Auth |
|------|------|
| `/dashboard` | cookie |
| `/dashboard/bloqueio` | cookie |
| `/dashboard/rastreios` | cookie |
| `/r/[token]` | público |
