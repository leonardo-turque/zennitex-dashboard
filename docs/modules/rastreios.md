# Módulo: Rastreios

## Dados

Tabela JPA `rastreios` (database `zennitex_dashboard`):

- `cpf`, `cliente_nome`, `transportadora` (`MELHOR_ENVIO` | `CORREIOS`)
- `codigo_rastreio`, `provider_order_id`, `produto_nome`, `share_token`

## Integrações

### Melhor Envio (prioridade / configurado)

1. Se o código não for UUID → `GET /api/v2/me/orders/search?q=`
2. Status → `POST /api/v2/me/shipment/tracking` com `orders: [uuid]`
3. Link público ME: `https://www.melhorrastreio.com.br/rastreio/{codigo}`

Requer `MELHOR_ENVIO_ACCESS_TOKEN` + `MELHOR_ENVIO_USER_AGENT`.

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
