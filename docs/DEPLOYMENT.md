# Deployment Guide (V0.9 — INR 0 Free-Tier & Local Fallback)

## 1. Zero-Cost Hosting Stack (INR 0 / month)
Evolvia Stage 1 is designed to deploy with **INR 0 recurring cost** using hard-capped free tiers (no credit card required on Cloudflare Pages or Neon, and no automatic paid upgrades on Render Free):

| Layer | Provider | Free Tier Limits | Billing / Overage Behavior | Cold Start / Sleep |
|---|---|---|---|---|
| **Frontend + Proxy** | **Cloudflare Pages** (Free) | Unlimited bandwidth, 500 builds/month, 100,000 Pages Function requests/day | Hard-capped (returns 1027/1102 until UTC reset; no automatic charge) | Edge-instant (static); Functions < 10 ms CPU |
| **Backend API** | **Render** (Free Docker Web Service) | 512 MB RAM, shared CPU, 750 free workspace hrs/month | Free service; **do not** use Render Free PostgreSQL (expires after 30 days) | Spins down after 15 min inactivity (30–50s wake-up) |
| **Database** | **Neon** (Free PostgreSQL 16) | 1 GB storage, 100 CU-hours/month, 5 GB egress | Hard-capped (compute suspends or writes block; no automatic billing) | Scales to zero after 5 min inactivity (~1–3s wake-up) |
| **CI / Source** | **GitHub** (Free + Actions) | 2,000 CI minutes/month (public repos unlimited) | Hard-capped | N/A |

> **Commercial Production Note**: This free-tier stack is suited for demos, academic presentations, and early pilot usage. Commercial production requires always-on compute (e.g., Render Starter \$7/mo+), managed automated backups, and distributed rate limiting.

## 2. Same-Origin Cookie Architecture
Hosting frontend (`*.pages.dev`) and backend (`*.onrender.com`) on different domains triggers third-party cookie blocking in Safari and modern Chromium browsers. To keep `HttpOnly` refresh cookies (`evolvia_refresh`) as **1st-party same-origin cookies** without weakening `SameSite=Lax`:
- Cloudflare Pages Functions ([frontend/functions/api/[[path]].ts](file:///Volumes/study/Projects/evolvia/frontend/functions/api/%5B%5Bpath%5D%5D.ts) and [health.ts](file:///Volumes/study/Projects/evolvia/frontend/functions/actuator/health.ts)) proxy `/api/*` and `/actuator/health` from `https://<your-site>.pages.dev` to `BACKEND_ORIGIN` (`https://<your-service>.onrender.com`).
- `VITE_API_BASE_URL` is left empty (`""`) in Cloudflare Pages so the browser calls same-origin `/api/v1/...`.

## 3. 512 MB RAM Backend Optimization (Verified)
Configured in [backend/Dockerfile](file:///Volumes/study/Projects/evolvia/backend/Dockerfile) and [application-prod.yml](file:///Volumes/study/Projects/evolvia/backend/src/main/resources/application-prod.yml):
- JVM flags: `-Xms128m -Xmx256m -XX:MaxMetaspaceSize=112m -XX:+UseSerialGC -XX:+ExitOnOutOfMemoryError`
- HikariCP: `maximum-pool-size: 5`, `minimum-idle: 1`, `connection-timeout: 30000` (handles Neon wake-up)
- Measured in `docker run -m 512m --memory-swap 512m`: **296.5 MiB / 512 MiB (57.91%)**.

## 4. Environment Variables
### Render (Backend `SPRING_PROFILES_ACTIVE=prod`)
- `SPRING_PROFILES_ACTIVE=prod`
- `DB_URL=jdbc:postgresql://<neon-host>/<db>?sslmode=require`
- `DB_USERNAME=<neon-user>`
- `DB_PASSWORD=<neon-password>`
- `JWT_SECRET=<openssl rand -base64 32>`
- `JWT_EXPIRY_SECONDS=900`
- `REFRESH_EXPIRY_SECONDS=604800`
- `COOKIE_SECURE=true`
- `COOKIE_SAME_SITE=Lax`
- `CORS_ALLOWED_ORIGINS=https://<your-site>.pages.dev`

### Cloudflare Pages (Frontend)
- Build command: `npm ci && npm run build` (root directory: `frontend`)
- Output directory: `dist`
- `VITE_API_BASE_URL=` (empty for same-origin Pages Functions proxy)
- `BACKEND_ORIGIN=https://<your-render-service>.onrender.com`

## 5. Local Presentation Fallback (Zero Internet Core Flow)
For live college presentations without cloud dependency:
```sh
cp .env.example .env
# Fill POSTGRES_PASSWORD, DB_PASSWORD, JWT_SECRET
docker compose --profile fullstack up --build -d
# Frontend: http://localhost:3000 | Backend: http://localhost:8080 | DB: 5432
```
All core workflows (auth, onboarding, 60-MCQ assessments, career match, roadmaps, AI prompt generation, dashboard) run 100% locally. Only clicking external learning resource links requires internet.

