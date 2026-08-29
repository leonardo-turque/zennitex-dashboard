# Módulo: Rastreios

## Dados (Postgres hospedado)

Tabela JPA `rastreios` em `zennitex_dashboard`:

- `cpf`, `cliente_nome`, `transportadora` (`MELHOR_ENVIO` | `CORREIOS`)
- `codigo_rastreio`, `produto_nome`, `share_token`, `instancia`

## Lookup ao vivo

1. **Melhor Rastreio** GraphQL (por código)
2. Se vazio/indisponível e `FIRECRAWL_API_KEY` → scrape (pode falhar por Cloudflare)
3. Se `OPENROUTER_API_KEY` → `aiInsight` em português

## APIs autenticadas (JWT dashboard)

| Método | Rota | Uso |
|--------|------|-----|
| `GET` | `/api/v1/rastreios` | Lista da instância |
| `POST` | `/api/v1/rastreios` | Cadastra pedido |
| `GET` | `/api/v1/rastreios/{id}` | Detalhe + snapshot |
| `DELETE` | `/api/v1/rastreios/{id}` | Remove |

## APIs públicas (n8n / IA — sem JWT)

Base: `http://localhost:8080` (ou sua URL de API).

**GET e POST** são aceitos. Params podem ir na query **ou** no JSON body.

### 1) Lookup só pelo código (recomendado no n8n)

```http
GET /api/v1/public/rastreios/lookup?codigo=LGI-ME262ARTRN0BR
POST /api/v1/public/rastreios/lookup
Content-Type: application/json

{"codigo":"LGI-ME262ARTRN0BR"}
```

Aliases de `codigo`: `codigoRastreio`, `trackingCode`, `code` (query ou body).

Resposta (`TrackingSnapshot`):

```json
{
  "status": "DELIVERED",
  "statusLabel": "DELIVERED",
  "trackingCode": "LGI-ME262ARTRN0BR",
  "trackingUrl": "https://melhorrastreio.com.br/app/loggi/LGI-ME262ARTRN0BR",
  "estimatedDelivery": "2026-07-20T16:43:38Z",
  "events": [{ "descricao": "Entregue", "detalhe": "...", "dataHora": "...", "local": null }],
  "aiInsight": "Seu pacote foi entregue...",
  "enrichmentSource": "melhor_rastreio+ai"
}
```

### 2) Pedidos do CPF na instância (cadastro + tracking)

```http
GET /api/v1/public/rastreios?cpf=12699794937&instancia=Clicars
POST /api/v1/public/rastreios
Content-Type: application/json

{"cpf":"12699794937","instancia":"Clicars"}
```

- `cpf` deve ser **string** com 11 dígitos (não number — evita notação científica no n8n)
- `instancia` é case-insensitive (`clicars` → `Clicars`); default `Clicars`
- Alias: `documento` = `cpf`

### 3) Pedidos da instância (filtro opcional por código)

```http
GET /api/v1/public/rastreios/by-instancia?instancia=Clicars
GET /api/v1/public/rastreios/by-instancia?instancia=Clicars&codigo=AD707622508BR
```

### 4) Share token (página `/r/{token}`)

```http
GET /api/v1/public/rastreios/share/{shareToken}
```

## n8n

### HTTP Request (simples)

- Method: `GET` ou `POST`
- URL: `{{$env.ZENNITEX_API}}/api/v1/public/rastreios/lookup`
- Query/JSON: `codigo` = código recebido no chat
- Sem autenticação

Para listar pedidos do cliente:

- URL: `.../api/v1/public/rastreios`
- Query/JSON: `cpf` (string!) + `instancia`

### AI Agent Tool (importante)

O erro `Request failed with status code 400` com CPF inválido acontece quando o tool manda o texto literal:

```text
{$fromAI('cpf', 'CPF do cliente só com 11 dígitos', 'string')}
```

em vez do valor resolvido.

**Correto no tool:**

1. Defina parâmetros do tool (`cpf`, `codigo`) como campos preenchidos pelo modelo
2. Na URL/body use a expressão do n8n que referencia o parâmetro já resolvido (não cole `{$fromAI(...)}` como string fixa na URL)
3. Sempre envie `cpf` como **string**
4. Prefira `POST` + JSON body se o HTTP Tool do Agent usar POST por padrão

Exemplo de body no tool:

```json
{
  "cpf": "{{ $json.cpf }}",
  "instancia": "Clicars"
}
```

ou, no HTTP Request Tool do Agent, mapeie o parâmetro `cpf` para a query/body dinamicamente.

## UI

- `/dashboard/rastreios` — cadastro
- `/dashboard/rastreios/[id]` — detalhe + AI
- `/r/[token]` — página pública

## Env

```bash
OPENROUTER_API_KEY=...          # aiInsight
OPENROUTER_MODEL=deepseek/deepseek-v4-flash
FIRECRAWL_API_KEY=...           # opcional
FIRECRAWL_ON_UNAVAILABLE_ONLY=true
TRACKING_AI_ENABLED=true
TRACKING_LEGACY_APIS_ENABLED=false
```
