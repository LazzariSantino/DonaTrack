#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."

archivos=("$@")
compose() { docker compose ${archivos[@]+"${archivos[@]}"} "$@"; }

restaurar() {
  echo "Restaurando notificaciones, logística y n8n como dice el .env..."
  compose up -d --no-deps notificaciones-service logistica-service n8n
}
trap restaurar EXIT

compose stop n8n
NOTIFICACIONES_ENVIO_SIMULADO=true API_RUTAS_MOCK_ENABLED=true \
  compose up -d --no-deps --wait notificaciones-service logistica-service
compose --profile demo run --rm --build sembrador
