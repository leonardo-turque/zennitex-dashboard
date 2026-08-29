# Segurança

## Secrets

- Nunca committe `.env`, `application-local.yaml` ou tokens
- Exemplos versionados terminam em `.example`
- Tokens de transportadoras só no **backend**

## Auth

- JWT em cookie httpOnly (`zennitex_auth_token`) no browser
- Middleware Next protege `/dashboard/**`
- Spring: autenticado exceto `/api/v1/auth/**`, `/api/v1/public/**`, `/actuator/health`

## APIs públicas de rastreio (n8n)

| Rota | Params | Métodos |
|------|--------|---------|
| `/api/v1/public/rastreios/lookup` | `codigo` (aliases: `codigoRastreio`, `trackingCode`, `code`) | GET, POST |
| `/api/v1/public/rastreios` | `cpf` (+ `instancia`, default `Clicars`) | GET, POST |
| `/api/v1/public/rastreios/by-instancia` | `instancia` (+ `codigo` opcional) | GET, POST |
| `/api/v1/public/rastreios/share/{token}` | path | GET |

Sem JWT. Query **ou** JSON body. `cpf` sempre como string. Em produção, considere rate-limit ou API key se a exposição crescer.

Se o n8n AI Agent mandar literal `{$fromAI(...)}`, a API responde 400 explicando o misconfig do tool.

## GitHub

- Sem push direto na `main`
- Features via PR
- Releases com tags anotadas (`vX.Y.Z`)
- PATs com escopo mínimo; rotacione se expostos em chat/logs

## Dependências Docker

- Containers rodam como usuário não-root
- Multi-stage reduz superfície da imagem final
