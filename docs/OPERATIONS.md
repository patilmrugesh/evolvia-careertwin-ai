# Operations Runbook (V0.9)

## 1. Observability & Health Checks
- `RequestLoggingFilter` attaches `X-Request-Id` to every response and logs `method`, `path`, `status`, `durationMs`, and `requestId` (never logging passwords, JWTs, cookies, or `Authorization` headers).
- Health probes:
  - `GET /actuator/health` → `{"status":"UP","groups":["liveness","readiness"]}`
  - `GET /actuator/health/liveness` → `{"status":"UP"}`
  - `GET /actuator/health/readiness` → `{"status":"UP"}`

## 2. PostgreSQL Backup & Restore Procedure
### Backup
```sh
docker exec evolvia-postgres-1 pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc -f /tmp/evolvia_backup.dump
docker cp evolvia-postgres-1:/tmp/evolvia_backup.dump ./evolvia_backup_$(date +%Y%m%d).dump
```
### Disposable Restore Test (Never run against live prod DB)
```sh
docker exec evolvia-postgres-1 psql -U "$POSTGRES_USER" -d postgres -c "CREATE DATABASE evolvia_restore_test;"
docker exec evolvia-postgres-1 pg_restore -U "$POSTGRES_USER" -d evolvia_restore_test /tmp/evolvia_backup.dump
docker exec evolvia-postgres-1 psql -U "$POSTGRES_USER" -d postgres -c "DROP DATABASE evolvia_restore_test;"
```

## 3. Flyway Migrations
- Flyway runs automatically on startup (`baseline-on-migrate: false`, `out-of-order: false`, Hibernate `ddl-auto: validate`).
- Never edit applied migrations (`V0_1`–`V6`); always add `V7__*.sql` for schema evolution.

## 4. Free-Tier Cold Starts & Quota Monitoring
- **Render Free**: Spins down after 15 min idle (30–50s wake-up). Cloudflare Pages Functions allow a `55s` upstream timeout and the frontend allows `60s`, distinguishing transient `503`/`504`/network errors from `401` so active sessions are never falsely logged out during wake-up and assessment answers remain preserved in state. No artificial keep-alive traffic is generated.
- **Neon Free**: Compute scales to zero after 5 min idle (~1–3s wake-up). `hikari.connection-timeout: 30000` handles wake-up transparently. Monitor 1 GB storage and 100 CU-hours/month in the Neon dashboard.
- **Cloudflare Pages**: Monitor 100,000 daily Function requests in Cloudflare dashboard.

## 5. Troubleshooting
- **Startup fails with `JWT_SECRET` error**: Ensure `JWT_SECRET` is ≥ 32 UTF-8 bytes (`openssl rand -base64 32`).
- **401 on page reload**: Verify `CORS_ALLOWED_ORIGINS` matches the exact frontend origin and `COOKIE_SECURE` matches `http` (`false`) vs `https` (`true`).

