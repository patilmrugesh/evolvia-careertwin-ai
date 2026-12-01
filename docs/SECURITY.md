# Security Architecture (V0.9)

## 1. Authentication & Session Lifecycle
- **Access Tokens**: Short-lived HS256 JWTs (`900s` = 15 min in production) stored strictly in frontend module memory (`api.ts`), never in `localStorage` or `sessionStorage`.
- **Refresh Tokens**: 256-bit opaque random tokens (`SecureRandom`) stored in PostgreSQL (`refresh_tokens`) strictly as **SHA-256 hex hashes** (`token_hash`).
- **HttpOnly Cookie**: `evolvia_refresh` (`HttpOnly`, `Path=/api/v1/auth`, `SameSite=Lax`, `Secure=true` in `prod`).
- **Single-Use Rotation & Reuse Detection**: Every `POST /api/v1/auth/refresh` locks the token row (`FOR UPDATE`), revokes the used token, and issues a replacement in the same `family_id`. Replaying a previously rotated token triggers immediate family-wide revocation (`refreshTokenRepository.revokeFamily(...)`) committed via `noRollbackFor = UnauthorizedException.class` and returns `401 REFRESH_TOKEN_REUSED`.
- **Logout & Access Token Limitation**: `POST /api/v1/auth/logout` revokes the entire `family_id` server-side and clears the cookie (`Max-Age=0`). Cross-tab logout and refresh are synchronized via `BroadcastChannel('evolvia-auth')` and `navigator.locks` (`evolvia-refresh-lock`) so simultaneous multi-tab reloads do not trigger false refresh-token reuse. Previously issued stateless access JWTs remain valid until their 15-minute expiry (`900s`) after logout.

## 2. CORS & CSRF Posture
- **CORS** ([CorsConfig.java](file:///Volumes/study/Projects/evolvia/backend/src/main/java/com/evolvia/backend/config/CorsConfig.java)): `allowCredentials(true)` restricted strictly to exact `CORS_ALLOWED_ORIGINS` (never `*`), allowing `X-Requested-With`.
- **CSRF**:
  - All resource/business APIs require `Authorization: Bearer <token>` (immune to CSRF).
  - Cookie-authenticated endpoints (`POST /api/v1/auth/refresh`, `POST /api/v1/auth/logout`) enforce: (1) `SameSite=Lax` + same-origin Cloudflare Pages Functions proxy (`Cache-Control: no-store`, allowlisted `/api/v1/` + `/actuator/health` paths), (2) `Sec-Fetch-Site != cross-site` (`403 CSRF_REJECTED`), (3) `Origin` must match `CORS_ALLOWED_ORIGINS` if present (`403`), and (4) required `X-Requested-With: XMLHttpRequest` header (`403 CSRF_HEADER_MISSING`, blocking cross-site `<form>` submissions).

## 3. Rate Limiting ([RateLimitingFilter.java](file:///Volumes/study/Projects/evolvia/backend/src/main/java/com/evolvia/backend/config/RateLimitingFilter.java))
- Fixed-window 60-second layered buckets returning `429 RATE_LIMIT_EXCEEDED` with `Retry-After`:
  - `POST /api/v1/auth/register`, `POST /api/v1/auth/login` (layered defense):
    1. **Per-IP**: `20 req/min` via `request.getRemoteAddr()` (with `server.forward-headers-strategy: native` Tomcat `RemoteIpValve` and client forwarding headers stripped in Cloudflare Pages Functions).
    2. **Per-Account**: `10 req/min` keyed by `SHA-256` of normalized `email` (never logging raw emails; auto-expires in 60s so legitimate students cannot be permanently locked out).
    3. **Global Auth Burst**: `120 req/min` across all auth traffic to protect the 512 MB instance and database from distributed attacks.
  - `POST /api/v1/auth/refresh`: `30 req/min` per IP.
  - `POST /api/v1/assessments/{start,submit}`, `POST /api/v1/roadmaps`, `POST /api/v1/roadmaps/*/regenerate`: `30 req/min` per authenticated `userId` (or IP).
- **Proxy boundary & bounded storage**: Never reads client-supplied `X-Forwarded-For` directly in `RateLimitingFilter`; `FilterRegistrationBean` disables duplicate servlet-container registration so the filter runs once inside `SecurityFilterChain`, and `frontend/functions/api/[[path]].ts` strips client-supplied forwarding headers (`x-forwarded-for`, `forwarded`, `x-real-ip`, `true-client-ip`). Expired buckets are evicted periodically and total map size is capped at `10,000` entries. Single-instance in-memory state is a documented MVP limitation. Verified in production against both direct Render and Cloudflare Pages with rotating forged `X-Forwarded-For` headers (`10 × 401`, `2 × 429` + `Retry-After`).
- **Credential Rotation & Remediation**: `JWT_SECRET` rotated in Render, existing `refresh_tokens` revoked in Neon PostgreSQL, and post-rotation authentication verified (`register` 201 / `login` 200 / `refresh` 200 / `logout` 204).

## 4. Security Headers & Hardening
- `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: strict-origin-when-cross-origin`, `Content-Security-Policy: default-src 'self'; frame-ancestors 'none'`.
- Public registration enforces `STUDENT` role (`403` on privileged roles).
- Ownership derived strictly from `AuthenticatedUser`; cross-user access returns `404`.
- Request size limits: `1 MB` max form/multipart. Stack traces suppressed (`server.error.include-stacktrace: never`).
- Actuator exposes `/actuator/health` (`liveness`/`readiness`) with `show-details: never`.

## 5. Dependency & Container Audits
- **Frontend**: `npm audit --omit=dev` → **0 vulnerabilities**.
- **Backend**: Upgraded `spring-boot-starter-parent` to `3.5.16` and pinned `postgresql` to `42.7.15`, `jackson-bom` to `2.21.7` (resolving `GHSA-7hhh-6rmp-j9qf`), and `tomcat` to `10.1.62` (resolving `CVE-2026-65905`, `CVE-2026-65637`, `CVE-2026-68525`, `CVE-2026-65182`). `jjwt 0.12.6`, `flyway`, `postgresql 42.7.15`, `jackson-core 2.21.7`, `tomcat-embed-core 10.1.62`, and `spring-security` have **0** critical/high advisories. Only 2 unreachable `spring-webmvc 6.2.19` CRITICAL advisories (`GHSA-j9f9-w8pj-32f8` SSE view fragments; `GHSA-pc63-qcmh-9cmg` `XsltView`) and `log4j-api 2.24.3` (`GHSA-qv9r-c865-cp47` `MapMessage`) remain, none of which are reachable in Evolvia's JSON `@RestController` API. `DaoAuthenticationProvider` is not configured or used.
- **Container Scan (`docker scout quickview`)**: `evolvia-backend:v1.0-cand` (`eclipse-temurin:21-jre-jammy`, 0C/0H base) reported `2C 0H 52M 8L` (the 2 unreachable Spring MVC advisories); `evolvia-frontend:v1.0-cand` (`nginx:alpine-slim`, local Compose fallback only) reported `1C 1H 0M 0L`.

