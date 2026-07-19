#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
COMPOSE_FILE="$ROOT/infra/docker/docker-compose.yml"
ENV_FILE="$ROOT/infra/docker/.env"

usage() {
  cat <<EOF
Uso: ./scripts/docker.sh <comando>

  up       Sobe a stack (build)
  down     Para a stack
  logs     Segue logs
  ps       Status dos containers

Requer: $ENV_FILE (copie de .env.example)
EOF
}

if [[ ! -f "$ENV_FILE" ]]; then
  echo "Crie $ENV_FILE a partir de infra/docker/.env.example" >&2
  exit 1
fi

cmd="${1:-}"
case "$cmd" in
  up)   docker compose -f "$COMPOSE_FILE" --env-file "$ENV_FILE" up --build -d ;;
  down) docker compose -f "$COMPOSE_FILE" --env-file "$ENV_FILE" down ;;
  logs) docker compose -f "$COMPOSE_FILE" --env-file "$ENV_FILE" logs -f ;;
  ps)   docker compose -f "$COMPOSE_FILE" --env-file "$ENV_FILE" ps ;;
  *)    usage; exit 1 ;;
esac
