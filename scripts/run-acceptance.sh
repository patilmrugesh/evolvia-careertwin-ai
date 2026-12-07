#!/usr/bin/env bash
set -euo pipefail

# Single-command isolated Release Acceptance Test runner for Evolvia.
# Usage:
#   ./scripts/run-acceptance.sh           # Full acceptance suite
#   ./scripts/run-acceptance.sh --smoke   # Fast @smoke acceptance subset

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MODE="full"
if [[ "${1:-}" == "--smoke" ]]; then
  MODE="smoke"
fi

NET_NAME="evolvia-uat-net"
PG_NAME="evolvia-uat-pg"
APP_NAME="evolvia-uat-app"
IMAGE_TAG="${EVOLVIA_ACCEPTANCE_IMAGE:-evolvia-backend:acceptance}"
PG_PORT="${EVOLVIA_UAT_PG_PORT:-15438}"
APP_PORT="${EVOLVIA_UAT_APP_PORT:-18088}"
UI_PORT="${EVOLVIA_UAT_UI_PORT:-15175}"
PREVIEW_PID=""

cleanup() {
  if [[ -n "$PREVIEW_PID" ]] && kill -0 "$PREVIEW_PID" >/dev/null 2>&1; then
    kill "$PREVIEW_PID" >/dev/null 2>&1 || true
  fi
  docker rm -f "$APP_NAME" "$PG_NAME" >/dev/null 2>&1 || true
  docker network rm "$NET_NAME" >/dev/null 2>&1 || true
}
trap cleanup EXIT

cleanup

if [[ "${SKIP_DOCKER_BUILD:-0}" != "1" ]]; then
  echo "[1/5] Building backend Docker image (${IMAGE_TAG})..."
  docker build -t "$IMAGE_TAG" "$ROOT_DIR/backend"
fi

echo "[2/5] Booting isolated PostgreSQL 16 + 512 MiB backend..."
docker network create "$NET_NAME" >/dev/null
docker run -d --name "$PG_NAME" --network "$NET_NAME" \
  -e POSTGRES_DB=evolvia -e POSTGRES_USER=evolvia_app -e POSTGRES_PASSWORD=uatpass \
  -p "${PG_PORT}:5432" postgres:16-alpine >/dev/null

for _ in $(seq 1 30); do
  if docker exec "$PG_NAME" pg_isready -U evolvia_app -d evolvia >/dev/null 2>&1; then
    break
  fi
  sleep 1
done

docker run -d --name "$APP_NAME" --network "$NET_NAME" \
  -m 512m --memory-swap 512m -p "${APP_PORT}:8080" \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e DB_URL="jdbc:postgresql://${PG_NAME}:5432/evolvia" \
  -e DB_USERNAME=evolvia_app -e DB_PASSWORD=uatpass \
  -e JWT_SECRET=acceptance-disposable-jwt-secret-at-least-32-chars \
  -e CORS_ALLOWED_ORIGINS="http://localhost:${UI_PORT}" \
  "$IMAGE_TAG" >/dev/null

for _ in $(seq 1 60); do
  if curl -sf "http://localhost:${APP_PORT}/actuator/health" | grep -q '"UP"'; then
    break
  fi
  sleep 2
done

curl -sf "http://localhost:${APP_PORT}/actuator/health" | grep -q '"UP"'
echo "Backend ready: $(curl -sf "http://localhost:${APP_PORT}/actuator/info")"

echo "[3/5] Building frontend & starting isolated vite preview on :${UI_PORT}..."
cd "$ROOT_DIR/frontend"
if [[ "${SKIP_FRONTEND_BUILD:-0}" != "1" ]]; then
  npm run build
fi

VITE_API_PROXY_TARGET="http://localhost:${APP_PORT}" \
  npx vite preview --port "${UI_PORT}" --strictPort >/tmp/evolvia-uat-preview.log 2>&1 &
PREVIEW_PID=$!

for _ in $(seq 1 30); do
  if curl -sf "http://localhost:${UI_PORT}" >/dev/null 2>&1; then
    break
  fi
  sleep 1
done

echo "[4/5] Running Playwright release acceptance suite (${MODE})..."
if [[ "$MODE" == "smoke" ]]; then
  ACCEPTANCE_BASE_URL="http://localhost:${UI_PORT}" npm run acceptance:smoke
else
  ACCEPTANCE_BASE_URL="http://localhost:${UI_PORT}" npm run acceptance
fi

echo "[5/5] Acceptance suite complete. Report: frontend/playwright-report/index.html"
