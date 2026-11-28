#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."

archivos=("$@")
compose() { docker compose ${archivos[@]+"${archivos[@]}"} "$@"; }

echo "Esto borra TODOS los datos (bases, fotos locales y colas) y vuelve a sembrar la demo."
read -r -p "Escribí BORRAR para seguir: " respuesta
[ "$respuesta" = "BORRAR" ] || { echo "Cancelado."; exit 1; }

compose down -v
compose up -d --build --wait || compose up -d --wait
docker/demo/sembrar.sh "$@"
