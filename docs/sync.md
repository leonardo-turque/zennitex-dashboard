# Sync — Frontend ↔ Backend

Documento de contrato entre o frontend Next.js e a API Spring Boot.

## Autenticação

- Cookie httpOnly no browser: `zennitex_auth_token` (JWT da aplicação).
- Chamadas server-side ao Java usam header `Authorization: Bearer <token>`.
- Rotas públicas: `/api/v1/auth/**`.
- Demais rotas exigem JWT válido.

## Auth

### `POST /api/v1/auth/login/manual`

Body:

```json
{ "email": "user@empresa.com", "instancia": "clicars" }
```

Response `200`:

```json
{ "token": "<jwt>" }
```

### `POST /api/v1/auth/login/google`

Body:

```json
{ "googleToken": "<id_token_ou_access_token>", "email": "user@gmail.com" }
```

Response `200`:

```json
{ "token": "<jwt>" }
```

## Dashboard — Visão Geral

### `GET /api/v1/dashboard/overview`

- Auth: Bearer JWT (claim `instancia` define o tenant/filtro no backend).
- Consumido pelo frontend via server action `getDashboardOverview()` em `app/dashboard/actions.ts` (BFF no server Next — sem chamada direta do browser ao Java).

Response `200`:

```json
{
  "kpi": {
    "totalMessages30d": 0,
    "totalMessages7d": 0,
    "totalMessages24h": 0,
    "uniqueCustomers30d": 0,
    "uniqueCustomers7d": 0,
    "uniqueCustomers24h": 0
  },
  "timeSeries30d": [
    { "date": "2026-06-18", "messages": 12, "customers": 4 }
  ],
  "timeSeries7d": [
    { "date": "2026-07-12", "messages": 3, "customers": 2 }
  ],
  "timeSeries24h": [
    { "hour": "14:00", "messages": 1, "customers": 1 }
  ],
  "historicalFallback": false
}
```

### Observações de formato

| Campo | Formato esperado |
|---|---|
| `date` | `YYYY-MM-DD` (exibido no gráfico como `18 jun`) |
| `hour` | `HH:mm` ou hora (`14` / `14:00`) |
| contadores | inteiros (`long` no Java → `number` no TS) |
| `historicalFallback` | `true` se a janela recente (30d) estiver vazia e a API retornar o histórico disponível |

### Erros

| Status | Comportamento no frontend |
|---|---|
| `401` / `403` | Log no server; UI: “Não foi possível carregar os dados…” |
| `5xx` / rede | Idem |
| todos KPIs `0` | Estado vazio: “Nenhuma mensagem encontrada nos últimos 30 dias.” |

## Frontend → Backend (resumo)

| UI / Action | Método | Rota backend |
|---|---|---|
| Login manual | `POST` | `/api/v1/auth/login/manual` |
| Login Google (após OAuth Next) | `POST` | `/api/v1/auth/login/google` |
| Visão Geral (`getDashboardOverview`) | `GET` | `/api/v1/dashboard/overview` |
