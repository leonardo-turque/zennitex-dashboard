# Docker

Stack de aplicação em [`infra/docker/`](../infra/docker/).

Postgres e Mongo permanecem **externos** (já existentes). O Compose sobe apenas:

- `backend` — Spring Boot `:8080`
- `frontend` — Next.js standalone `:3000`

## Pré-requisitos

- Docker Engine + Compose v2
- Acesso de rede aos hosts de Postgres/Mongo
- Arquivo `infra/docker/.env` preenchido

## Subir

```bash
cp infra/docker/.env.example infra/docker/.env
# edite secrets e hosts

docker compose -f infra/docker/docker-compose.yml --env-file infra/docker/.env up --build
```

- App: http://localhost:3000  
- API: http://localhost:8080  

## Parar

```bash
docker compose -f infra/docker/docker-compose.yml --env-file infra/docker/.env down
```

## Imagens

| Serviço | Dockerfile | Build |
|---------|------------|--------|
| backend | `backend/Dockerfile` | multi-stage Maven → JRE 26 |
| frontend | `frontend/Dockerfile` | multi-stage Node 22 → standalone |

Build args do front (`NEXT_PUBLIC_*`) são injetados no `docker compose` via `args`.

## Health / logs

```bash
docker compose -f infra/docker/docker-compose.yml --env-file infra/docker/.env ps
docker compose -f infra/docker/docker-compose.yml --env-file infra/docker/.env logs -f backend
docker compose -f infra/docker/docker-compose.yml --env-file infra/docker/.env logs -f frontend
```

## Notas

- `SPRING_PROFILES_ACTIVE=prod` no container backend
- Não monte `application-local.yaml` em produção
- Para sandbox Melhor Envio: `MELHOR_ENVIO_BASE_URL=https://sandbox.melhorenvio.com.br`
- CORS do backend libera `http://localhost:3000` por padrão; ajuste em `SecurityConfig` se usar outro domínio
