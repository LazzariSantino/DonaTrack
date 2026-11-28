#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."

compose() { docker compose -f docker-compose.yml -f docker-compose.prod.yml "$@"; }

# Con 2 vCPU, compilar con los servicios Java arriba satura la VM y autoheal los reinicia en bucle.
# Las bases, Rabbit, Caddy y la observabilidad quedan arriba.
compose stop autoheal gps-simulador front-server api-gateway auth-service donaciones-service \
  logistica-service incentivos-service notificaciones-service
compose up -d --build --wait || compose up -d --wait
