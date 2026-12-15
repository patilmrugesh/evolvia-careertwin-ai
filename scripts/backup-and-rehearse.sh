#!/usr/bin/env bash
set -euo pipefail

# Secure local production PostgreSQL 16 backup, checksum, isolated restore,
# V18 Flyway migration rehearsal, and data-integrity verification script.
# Connection strings are prompted privately (no echo) and never stored in Git or disk.

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BACKUP_DIR="${HOME}/evolvia-backups"
TIMESTAMP="$(date -u +%Y%m%dT%H%M%SZ)"
DUMP_FILE="evolvia-prod-pre-v15-${TIMESTAMP}.dump"
DUMP_PATH="${BACKUP_DIR}/${DUMP_FILE}"
SHA_PATH="${DUMP_PATH}.sha256"

NET_NAME="evolvia-restore-net"
PG_NAME="evolvia-restore-pg"
APP_NAME="evolvia-restore-app"
APP_PORT="${EVOLVIA_RESTORE_PORT:-18089}"
IMAGE_TAG="${EVOLVIA_RESTORE_IMAGE:-evolvia-backend:acceptance}"

cleanup() {
  unset PROD_DB_URL || true
  docker rm -f "$APP_NAME" "$PG_NAME" >/dev/null 2>&1 || true
  docker network rm "$NET_NAME" >/dev/null 2>&1 || true
}
trap cleanup EXIT

mkdir -p "$BACKUP_DIR"
chmod 700 "$BACKUP_DIR"

echo "Enter direct production PostgreSQL connection string (input hidden):"
read -rs PROD_DB_URL
echo ""
if [[ -z "${PROD_DB_URL}" ]]; then
  echo "ERROR: Empty connection string." >&2
  exit 1
fi

echo "[1/6] Running PostgreSQL 16 pg_dump via Docker into ${DUMP_PATH}..."
docker run --rm \
  -e PGSSLMODE=require \
  -v "${BACKUP_DIR}:/backups" \
  postgres:16-alpine \
  pg_dump "$PROD_DB_URL" --format=custom --no-owner --no-acl -f "/backups/${DUMP_FILE}"

unset PROD_DB_URL
chmod 600 "$DUMP_PATH"

echo "[2/6] Generating and verifying SHA-256 checksum..."
(cd "$BACKUP_DIR" && shasum -a 256 "$DUMP_FILE" > "${DUMP_FILE}.sha256")
chmod 600 "$SHA_PATH"
(cd "$BACKUP_DIR" && shasum -a 256 -c "${DUMP_FILE}.sha256")
ls -lh "$DUMP_PATH" "$SHA_PATH"

echo "[3/6] Booting isolated PostgreSQL 16 restore container..."
docker rm -f "$APP_NAME" "$PG_NAME" >/dev/null 2>&1 || true
docker network rm "$NET_NAME" >/dev/null 2>&1 || true
docker network create "$NET_NAME" >/dev/null
docker run -d --name "$PG_NAME" --network "$NET_NAME" \
  -e POSTGRES_DB=evolvia -e POSTGRES_USER=evolvia_app -e POSTGRES_PASSWORD=restorepass \
  postgres:16-alpine >/dev/null

for _ in $(seq 1 30); do
  if docker exec "$PG_NAME" pg_isready -U evolvia_app -d evolvia >/dev/null 2>&1; then
    break
  fi
  sleep 1
done

echo "[4/6] Restoring backup into isolated PostgreSQL 16 (filtering Neon pg_attver metadata)..."
docker run --rm --network "$NET_NAME" \
  -e PGPASSWORD=restorepass \
  -v "${BACKUP_DIR}:/backups:ro" \
  postgres:16-alpine \
  sh -c "pg_restore --no-owner --no-acl -f - '/backups/${DUMP_FILE}' | grep -v 'SET (pg_attver=' | psql -h '${PG_NAME}' -U evolvia_app -d evolvia -v ON_ERROR_STOP=1 -q"

echo "--- Pre-migration (restored) counts ---"
docker exec "$PG_NAME" psql -U evolvia_app -d evolvia -c \
  "SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank;" \
  -c "SELECT (SELECT count(*) FROM users) AS users, (SELECT count(*) FROM assessment_attempts) AS attempts, (SELECT count(*) FROM questions WHERE review_status='PUBLISHED') AS published_questions, (SELECT count(*) FROM skills) AS skills, (SELECT count(*) FROM skill_topics) AS topics, (SELECT count(*) FROM skill_subtopics) AS subtopics;"

echo "[5/6] Rehearsing V18 Flyway migration with ${IMAGE_TAG} (512 MiB)..."
if ! docker image inspect "$IMAGE_TAG" >/dev/null 2>&1; then
  docker build -t "$IMAGE_TAG" "$ROOT_DIR/backend"
fi

docker run -d --name "$APP_NAME" --network "$NET_NAME" \
  -m 512m --memory-swap 512m -p "${APP_PORT}:8080" \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e DB_URL="jdbc:postgresql://${PG_NAME}:5432/evolvia" \
  -e DB_USERNAME=evolvia_app -e DB_PASSWORD=restorepass \
  -e JWT_SECRET=restore-rehearsal-jwt-secret-at-least-32-chars \
  -e CORS_ALLOWED_ORIGINS=http://localhost:5173 \
  "$IMAGE_TAG" >/dev/null

for _ in $(seq 1 60); do
  if curl -sf "http://localhost:${APP_PORT}/actuator/health" | grep -q '"UP"'; then
    break
  fi
  sleep 2
done

curl -sf "http://localhost:${APP_PORT}/actuator/health"
echo ""
curl -sf "http://localhost:${APP_PORT}/actuator/info"
echo ""

echo "[6/6] Verifying post-migration integrity & async backfill..."
sleep 5
docker exec "$PG_NAME" psql -U evolvia_app -d evolvia -c \
  "SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank;" \
  -c "SELECT (SELECT count(*) FROM users) AS users, (SELECT count(*) FROM assessment_attempts) AS attempts, (SELECT count(*) FROM assessment_attempts WHERE status='SUBMITTED') AS submitted_attempts, (SELECT count(*) FROM questions WHERE review_status='PUBLISHED' AND active=true) AS published_questions, (SELECT count(*) FROM questions WHERE review_status='DRAFT' AND active=false) AS draft_questions, (SELECT count(*) FROM learning_resources WHERE active=true) AS curated_resources, (SELECT count(*) FROM competency_processing_log) AS processed_logs, (SELECT count(*) FROM student_competency_profiles WHERE is_active=true) AS active_profiles, (SELECT count(*) FROM learning_sessions) AS learning_sessions;"

echo "Backup & isolated V18 migration rehearsal PASSED."
