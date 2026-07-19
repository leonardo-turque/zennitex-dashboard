# Módulo: Rastreios

## Dados

Tabela JPA `rastreios` (database `zennitex_dashboard`):

- `cpf`, `cliente_nome`, `transportadora` (`MELHOR_ENVIO` | `CORREIOS`)
- `codigo_rastreio`, `provider_order_id`, `produto_nome`, `share_token`

## Integrações

### Melhor Envio / Melhor Rastreio

1. **Conta (opcional)** — se houver `MELHOR_ENVIO_ACCESS_TOKEN`:
   - `GET /api/v2/me/orders/search?q=` (UUID, protocolo ou tracking da loja)
   - `POST /api/v2/me/shipment/tracking` com UUID da etiqueta
2. **Fallback público** — Melhor Rastreio GraphQL por código de rastreio
   (`AP…BR` Correios, `LGI-…` Loggi, `BUS-…` Buslog, etc.)
3. Link público: `https://melhorrastreio.com.br/app/{transportadora}/{codigo}`

Token OAuth só é necessário para etiquetas da **sua** conta Melhor Envio.
Códigos públicos (como no site Melhor Rastreio) usam o fallback.

### Correios (opcional)

1. Token: `POST /token/v1/autentica` (Basic)
2. Rastro: `GET /srorastro/v1/objetos/{codigo}?resultado=T`

Requer `CORREIOS_USUARIO` + `CORREIOS_CODIGO_ACESSO`. Sem isso, a UI ainda cadastra o pedido; o snapshot ao vivo retorna indisponível.

## APIs

| Tipo | Rota |
|------|------|
| Auth | `/api/v1/rastreios` CRUD + detalhe |
| Pública | `/api/v1/public/rastreios?cpf=&instancia=` |
| Share | `/api/v1/public/rastreios/share/{token}` |

Contrato completo: [sync.md](../sync.md#rastreios).

## UI

- `/dashboard/rastreios` — cadastro + lista
- `/dashboard/rastreios/[id]` — detalhe + copiar link
- `/r/[token]` — página pública de compartilhamento
