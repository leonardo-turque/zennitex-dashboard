# Segurança

## Secrets

- Nunca committe `.env`, `application-local.yaml` ou tokens
- Exemplos versionados terminam em `.example`
- Tokens de transportadoras só no **backend**

## Auth

- JWT em cookie httpOnly (`zennitex_auth_token`) no browser
- Middleware Next protege `/dashboard/**`
- Spring: tudo autenticado exceto `/api/v1/auth/**` e `/api/v1/public/**`

## APIs públicas de rastreio

`GET /api/v1/public/rastreios` exige `cpf` + `instancia` (não é anônimo sem contexto).  
Não expõe dados de outras instancias. Considere rate-limit / API key em produção se a exposição crescer.

## GitHub

- Sem push direto na `main`
- Features via PR
- Releases com tags anotadas (`vX.Y.Z`)
- PATs com escopo mínimo; rotacione se expostos em chat/logs

## Dependências Docker

- Containers rodam como usuário não-root
- Multi-stage reduz superfície da imagem final
