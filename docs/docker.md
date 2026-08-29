# Docker

```bash
cp infra/docker/.env.example infra/docker/.env
# edite DB_URL, POSTGRES_HISTORICO_URL, JWT_SECRET_KEY
docker compose -f infra/docker/docker-compose.yml --env-file infra/docker/.env up --build
```

## Serviços

| Container | Porta | Papel |
|-----------|-------|-------|
| `zennitex-backend` | 8080 | API Spring Boot |
| `zennitex-frontend` | 3000 | Next.js |

Postgres (app + histórico) é **externo** via `.env`.

## URLs

| URL | Uso |
|-----|-----|
| http://localhost:3000 | Dashboard |
| http://localhost:8080/actuator/health | Health |
| http://localhost:8080/api/v1/public/rastreios/lookup?codigo=... | n8n / IA |
| http://localhost:8080/api/v1/public/rastreios?cpf=&instancia= | Pedidos por CPF |
