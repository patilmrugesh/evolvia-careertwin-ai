# Evolvia CI/CD Architecture & Release Operations

## 1. CI/CD Architecture

```mermaid
flowchart LR
  Dev[Developer / release/*] -->|Push / PR| GHA[GitHub Actions CI]
  GHA --> BE[Backend Job: Java 21 + Maven Verify + PG16 Testcontainers]
  GHA --> FE[Frontend Job: Node 24 + Tests + Oxlint + Audit + Vite Build]
  BE --> DK[Docker Job: 512 MiB Image + PG16 Flyway Boot Smoke]
  FE --> DK
  GHA -->|master green| Render[Render Backend: Spring Boot + Flyway -> Neon PG16]
  GHA -->|after backend verified| CF[Cloudflare Pages: React/Vite + Functions Proxy]
```

## 2. Workflow Triggers & Concurrency
- **Triggers**: `push` to `master` and `release/**`, `pull_request` targeting `master`, and `workflow_dispatch` for manual runs.
- **Concurrency**: `group: ${{ github.workflow }}-${{ github.ref }}` with `cancel-in-progress: ${{ github.ref != 'refs/heads/master' }}` so obsolete feature/release pushes cancel automatically without ever cancelling active `master` builds.
- **Failure Artifacts**: Surefire test reports are uploaded on backend failure with `retention-days: 7`.

## 3. Pipeline Stages
1. **Backend (`backend`)**: Java 21 Temurin, Maven dependency cache, `./mvnw verify -Dspring.profiles.active=test -B` (unit tests, Spring Boot MockMvc integration tests, longitudinal concurrency/idempotency tests, and PostgreSQL 16 Testcontainers Flyway `V0_1`–`V14` & `V12 -> V14` upgrade verification).
2. **Frontend (`frontend`)**: Node 24, npm cache, `npm ci`, `npm test` (20 unit tests), `npm run lint` (`oxlint`), `npm audit --omit=dev --audit-level=critical`, and `npm run build` (`tsc -b && vite build`).
3. **Docker 512 MiB Smoke & Playwright `@smoke` (`docker`)**: Builds `backend/Dockerfile` once, boots PostgreSQL 16 + `evolvia-backend:ci` constrained to `-m 512m --memory-swap 512m`, verifies `/actuator/health` (`UP`, dumping container logs on failure) and `/actuator/info` dynamically matching `application.yml` (`1.3.0`), and runs `npm run acceptance:smoke` against `vite preview` (uploading Playwright traces/screenshots on failure).
4. **Manual Full Release Acceptance (`.github/workflows/acceptance.yml`)**: `workflow_dispatch`-triggered workflow running `./scripts/run-acceptance.sh` (all 5 acceptance specs against isolated PostgreSQL 16 + 512 MiB backend + `vite preview`) and uploading the HTML report and screenshots (`retention-days: 7`). Container image vulnerability scanning via the free open-source **Trivy CLI** (`trivy image`) remains a zero-cost optional addition for a future CI iteration.

## 4. Controlled Backend-First Deployment Sequencing
Independent Render and Cloudflare Pages auto-deployments do **not** guarantee cross-service ordering. For releases with migrations or new APIs:
1. Create and restore-verify a Neon PostgreSQL 16 backup.
2. Temporarily pause Cloudflare Pages automatic `master` deployment.
3. Merge `release/vX.Y.Z` → `master` and wait for GitHub Actions CI to pass.
4. Deploy Backend on Render and verify Flyway migrations, `/actuator/health`, and `/actuator/info`.
5. Deploy Frontend on Cloudflare Pages and restore automatic `master` deployment.
6. Run live smoke tests and manual UAT before creating the annotated Git tag and GitHub Release.

## 5. Rollback & Recovery Strategy
- **Frontend/Backend Rollback Order**: Always restore the compatible prior Frontend on Cloudflare Pages **before** reverting Backend on Render.
- **Database Compatibility**: Migrations `V1`–`V14` are strictly additive. Never disable Flyway validation permanently and never destructively reverse migrations or overwrite live student data with an old backup without explicit authorization.
- **Failed Migration Recovery**: Fix forward with a new versioned migration (`V15+`); never edit an already-applied migration.

## 6. Infrastructure Cost & Limitations
- **Current Cost**: **INR 0/month** across GitHub Actions Free, Render Free (512 MiB), Cloudflare Pages Free, and Neon Free. Future free-tier limits and cold-start timings (`30–50s` Render, `1–3s` Neon) are not guaranteed.
