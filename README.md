# Zennitex Dashboard

Painel multi-tenant: overview (histórico Postgres), bloqueio de atendimento e rastreios.

## Stack

| Peça | Tech |
|------|------|
| API | Spring Boot (Java) |
| Web | Next.js |
| Dados | Postgres hospedado (`zennitex_dashboard` + `postgres` histórico) |

## Docs

| Doc | Conteúdo |
|-----|----------|
| [docs/architecture.md](./docs/architecture.md) | Visão geral |
| [docs/modules/rastreios.md](./docs/modules/rastreios.md) | **API de rastreio para n8n** |
| [docs/docker.md](./docs/docker.md) | Compose |
| [docs/environment.md](./docs/environment.md) | Variáveis |

## Subir local (Docker)

```bash
cp infra/docker/.env.example infra/docker/.env
# preencha DB_*, JWT_SECRET_KEY, OPENROUTER_API_KEY (opcional AI)
docker compose -f infra/docker/docker-compose.yml --env-file infra/docker/.env up --build
```

- Frontend: http://localhost:3000  
- API: http://localhost:8080  
- Rastreio n8n: `GET http://localhost:8080/api/v1/public/rastreios/lookup?codigo=...`

## Estrutura

```
├── backend/     # Spring Boot
├── frontend/    # Next.js
├── docs/
└── infra/docker/
```
