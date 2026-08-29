# Ambiente

## Obrigatório

| Grupo | Variáveis |
|-------|-----------|
| JWT | `JWT_SECRET_KEY`, `JWT_EXPIRATION` |
| Postgres app | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` |
| Postgres histórico | `POSTGRES_HISTORICO_URL` |
| URLs | `NEXT_PUBLIC_API_URL`, `API_INTERNAL_URL`, `PUBLIC_APP_BASE_URL` |

## Rastreio (opcional)

| Variável | Uso |
|----------|-----|
| `OPENROUTER_API_KEY` | `aiInsight` nos snapshots |
| `OPENROUTER_MODEL` | modelo (default deepseek) |
| `FIRECRAWL_API_KEY` | scrape fallback |
| `TRACKING_AI_ENABLED` | default `true` |
| `TRACKING_LEGACY_APIS_ENABLED` | default `false` |

Template: `infra/docker/.env.example`.
