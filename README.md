# Zennitex Dashboard

Painel multi-tenant de atendimento WhatsApp: métricas, bloqueios e rastreio de pedidos.

| Camada | Stack | Pasta |
|--------|--------|--------|
| API | Spring Boot 4 · Java 26 · JWT · JPA | [`backend/`](./backend) |
| Web | Next.js 16 · React 19 · TypeScript | [`frontend/`](./frontend) |
| Infra | Docker Compose | [`infra/docker/`](./infra/docker) |
| Docs | Arquitetura + contratos | [`docs/`](./docs) |

**Release:** [`v0.3.0`](https://github.com/leonardo-turque/zennitex-dashboard/releases/tag/v0.3.0)

## Funcionalidades

- Autenticação manual e Google (JWT + cookie httpOnly)
- **Visão Geral** — KPIs e séries (30d / 7d / 24h) a partir de `historico_mensagens`
- **Bloqueio de Atendimento** — CRUD com par BR (com/sem 9)
- **Rastreios** — pedidos por CPF (Melhor Envio / Correios), página pública `/r/{token}` e API aberta `cpf` + `instancia`

## Documentação

Comece por [`docs/README.md`](./docs/README.md).

| Doc | Assunto |
|-----|---------|
| [architecture.md](./docs/architecture.md) | Arquitetura |
| [environment.md](./docs/environment.md) | Env front vs back |
| [docker.md](./docs/docker.md) | Deploy Docker |
| [sync.md](./docs/sync.md) | Contrato HTTP |
| [security.md](./docs/security.md) | Segurança |
| [git-workflow.md](./docs/git-workflow.md) | Branches / PRs / tags |

## Quick start (local)

### Backend

```bash
cd backend
cp src/main/resources/application-local.yaml.example \
   src/main/resources/application-local.yaml
# preencha DB, JWT, MELHOR_ENVIO_ACCESS_TOKEN
./mvnw spring-boot:run
```

### Frontend

```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```

- App: http://localhost:3000  
- API: http://localhost:8080  

## Quick start (Docker)

```bash
cp infra/docker/.env.example infra/docker/.env
# edite hosts e secrets
docker compose -f infra/docker/docker-compose.yml --env-file infra/docker/.env up --build
```

Detalhes: [`docs/docker.md`](./docs/docker.md)

## Estrutura

```
zennitex-dashboard/
├── backend/                 # Spring Boot API
│   ├── Dockerfile
│   └── src/main/java/.../   # auth, dashboard, bloqueio, rastreio
├── frontend/                # Next.js App Router
│   ├── Dockerfile
│   └── app/dashboard/       # overview, bloqueio, rastreios
├── infra/docker/            # compose + .env.example
├── docs/                    # documentação
└── README.md
```

## Git (profissional)

- Desenvolver em `feat/*` — **nunca** push direto na `main`
- Integrar via Pull Request
- Release com tag anotada (`vX.Y.Z`)

Ver [`docs/git-workflow.md`](./docs/git-workflow.md).

## Segurança

- Secrets fora do Git
- Tokens Melhor Envio / Correios **somente no backend**
- Exemplos: `*.example`

## Licença

Privado — Zennitex.
