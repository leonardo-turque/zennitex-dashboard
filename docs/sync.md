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
| Bloqueios (`listBloqueios`) | `GET` | `/api/v1/bloqueio` |
| Criar bloqueio (`createBloqueio`) | `POST` | `/api/v1/bloqueio` |
| Excluir bloqueio (par com/sem 9) | `DELETE` | `/api/v1/bloqueio/{telefone}` |

## Bloqueio de Atendimento

Tabela: `bloqueio_atendimento` (database `postgres`, mesmo DS de `historico_mensagens`).

### `GET /api/v1/bloqueio`

- Auth: Bearer JWT (`instancia` do token).
- Lista **deduplicada**: só a variante **com 9 adicional** (BR) por número lógico.

Response `200`:

```json
{
  "items": [
    { "telefone": "5541984036057", "instancia": "Clicars" }
  ]
}
```

### `POST /api/v1/bloqueio`

Body:

```json
{ "telefone": "+554184036057" }
```

- Cria **2 linhas** para BR (com 9 e sem 9), `atendente = true`.
- Outros países: 1 linha.
- `409` se já existir qualquer variante do par.

### `DELETE /api/v1/bloqueio/{telefone}`

- Remove o **par completo** (com 9 e sem 9) da instância do JWT.
- `204` sucesso; `404` se nada for removido.

## Rastreios

Tabela JPA: `rastreios` (database principal `zennitex_dashboard`).

### Auth (JWT + instancia)

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/api/v1/rastreios` | Lista pedidos da instancia |
| `POST` | `/api/v1/rastreios` | Cria pedido |
| `GET` | `/api/v1/rastreios/{id}` | Detalhe + snapshot ao vivo (Melhor Envio / Correios) |
| `DELETE` | `/api/v1/rastreios/{id}` | Remove pedido |

`POST` body:

```json
{
  "cpf": "12345678901",
  "clienteNome": "Maria Silva",
  "transportadora": "MELHOR_ENVIO",
  "codigoRastreio": "ME23002OWZ7BR",
  "produtoNome": "Kit premium"
}
```

`transportadora`: `MELHOR_ENVIO` | `CORREIOS`.

**Melhor Envio (oficial):**
- Resolve etiqueta: `GET /api/v2/me/orders/search?q=`
- Status: `POST /api/v2/me/shipment/tracking` com UUID da etiqueta (`orders[]`, ≥ 36 chars)
- Aceita UUID ou código de rastreio no cadastro
- Env: `MELHOR_ENVIO_ACCESS_TOKEN` (+ `User-Agent` obrigatório)

**Correios (oficial SRO):**
- Token: `POST /token/v1/autentica` (Basic usuario:codigo-acesso)
- Rastro: `GET /srorastro/v1/objetos/{codigo}?resultado=T`
- Env: `CORREIOS_USUARIO`, `CORREIOS_CODIGO_ACESSO` (opcional até configurar)

### Público (sem JWT)

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/api/v1/public/rastreios?cpf=&instancia=` | Todos os pedidos do CPF na instancia + links |
| `GET` | `/api/v1/public/rastreios/share/{shareToken}` | Detalhe para página `/r/{token}` |

Exemplo resposta aberta:

```json
{
  "cpf": "12345678901",
  "instancia": "Clicars",
  "pedidos": [
    {
      "id": "...",
      "clienteNome": "Maria Silva",
      "transportadora": "MELHOR_ENVIO",
      "codigoRastreio": "ME23002OWZ7BR",
      "produtoNome": "Kit premium",
      "shareToken": "abc...",
      "shareUrl": "http://localhost:3000/r/abc...",
      "sharePath": "/r/abc...",
      "tracking": { "status": "posted", "statusLabel": "Postado", "events": [] }
    }
  ]
}
```

| UI | Rota frontend |
|---|---|
| Lista / criar | `/dashboard/rastreios` |
| Detalhe autenticado | `/dashboard/rastreios/{id}` |
| Página compartilhável | `/r/{shareToken}` |
