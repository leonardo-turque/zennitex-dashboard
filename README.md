# Zennitex Dashboard

Monorepo do painel de métricas de atendimento da AI no WhatsApp.

| Camada | Stack | Pasta |
|--------|--------|--------|
| API | Spring Boot (Java), JWT, JPA | `backend/` |
| Web | Next.js (TypeScript), App Router | `frontend/` |

Release atual: [`v0.2.0`](https://github.com/leonardo-turque/zennitex-dashboard/releases/tag/v0.2.0)

## O que faz

- Login manual (email + instância) e login Google
- Dashboard autenticado com KPIs e séries (30 dias, 7 dias, 24 horas)
- Dados de mensagens filtrados pela claim `instancia` do JWT
- Fallback histórico quando a janela recente está vazia

Contrato frontend ↔ backend: [`docs/sync.md`](docs/sync.md)

## Pré-requisitos

- Java 26+ e Maven Wrapper (`backend/mvnw`)
- Node.js 20+ (recomendado)
- PostgreSQL (app + histórico de mensagens)
- MongoDB (usuários / auth, conforme configuração)

## Setup rápido

### 1. Backend

```bash
cd backend
cp src/main/resources/application-local.yaml.example \
   src/main/resources/application-local.yaml
# Edite application-local.yaml com host, credenciais e JWT_SECRET_KEY
./mvnw spring-boot:run
```

O profile padrão é `local` (arquivo local **não** versionado). Em produção, use variáveis de ambiente e `SPRING_PROFILES_ACTIVE=prod`.

Variáveis principais (quando não usar o profile `local`):

| Variável | Uso |
|----------|-----|
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | Postgres da aplicação |
| `POSTGRES_HISTORICO_URL` | Postgres do `historico_mensagens` |
| `MONGO_HOST` / `MONGO_USERNAME` / `MONGO_PASSWORD` | MongoDB |
| `JWT_SECRET_KEY` | Chave HMAC Base64 (≥ 256 bits) |

API: `http://localhost:8080`

### 2. Frontend

```bash
cd frontend
cp .env.example .env
# Preencha NEXT_PUBLIC_* e Google OAuth
npm install
npm run dev
```

App: `http://localhost:3000`

**Nunca** committe `.env` ou `application-local.yaml`.

## Scripts úteis

```bash
# Backend
cd backend && ./mvnw test
cd backend && ./mvnw spring-boot:run

# Frontend
cd frontend && npm run lint
cd frontend && npm run build
```

## Fluxo Git (profissional)

Não fazemos push direto na `main` com código de feature.

| Quando | O quê |
|--------|--------|
| Trabalho do dia a dia | Branch `feat/…`, `fix/…`, `chore/…` |
| Revisar / integrar | **Pull Request** → `main` |
| Depois do merge | `main` recebe o código estável |
| Release | Tag anotada (`vX.Y.Z`) + GitHub Release |

A `main` existe como branch padrão e estável: é o **destino** dos PRs, não o lugar onde se desenvolve.

## Segurança

- Secrets só em env / arquivos locais gitignored
- Exemplos versionados: `frontend/.env.example`, `backend/.../application-local.yaml.example`
- Build (`backend/target/`, `frontend/.next/`, `node_modules/`) fora do Git

## Estrutura

```
zennitex-dashboard/
├── backend/          # Spring Boot API
├── frontend/         # Next.js app
├── docs/             # Contratos e notas
└── README.md
```

## Licença

Privado — Zennitex.
