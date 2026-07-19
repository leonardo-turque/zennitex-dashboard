# Módulo: Dashboard (Overview)

## Dados

Lê `historico_mensagens` no database `postgres` via `postgresJdbcTemplate`.

## API

`GET /api/v1/dashboard/overview` — KPIs 30d/7d/24h + séries.  
Se a janela recente estiver vazia e houver histórico, retorna `historicalFallback: true`.

## UI

`/dashboard` — KPIs + gráficos. Nav em `DashboardShell`.
