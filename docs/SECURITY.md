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
- Fixed-window 60-second buckets returning `429 RATE_LIMIT_EXCEEDED` with `Retry-After`:
  - `POST /api/v1/auth/register`, `POST /api/v1/auth/login`: `20 req/min` per IP (`request.getRemoteAddr()`).
  - `POST /api/v1/auth/refresh`: `30 req/min` per IP.
  - `POST /api/v1/assessments/{start,submit}`, `POST /api/v1/roadmaps`, `POST /api/v1/roadmaps/*/regenerate`: `30 req/min` per authenticated `userId` (or IP).
- **Proxy boundary & bounded storage**: Never trusts unverified client `X-Forwarded-For` directly; relies on Spring `server.forward-headers-strategy: framework` behind Render's TLS proxy. Expired buckets are evicted periodically and total map size is capped at `10,000` entries. Single-instance in-memory state is a documented MVP limitation.

## 4. Security Headers & Hardening
- `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: strict-origin-when-cross-origin`, `Content-Security-Policy: default-src 'self'; frame-ancestors 'none'`.
- Public registration enforces `STUDENT` role (`403` on privileged roles).
- Ownership derived strictly from `AuthenticatedUser`; cross-user access returns `404`.
- Request size limits: `1 MB` max form/multipart. Stack traces suppressed (`server.error.include-stacktrace: never`).
- Actuator exposes `/actuator/health` (`liveness`/`readiness`) with `show-details: never`.

## 5. Dependency Audits
- **Frontend**: `npm audit --omit=dev` → **0 vulnerabilities**.
- **Backend**: Audited all 86 runtime Maven dependencies via `osv.dev/v1/querybatch`: `jjwt` `0.12.6` and `flyway` reported 0 advisories; 18 Spring Boot `3.4.13`-managed packages reported advisories (including `pgjdbc 42.7.8` SCRAM DoS, `spring-security` X.509/DaoAuth, `tomcat-embed-core 10.1.50`, `jackson 2.18.5`). Unused auth providers (X.509, DaoAuthenticationProvider) are not enabled, PostgreSQL uses trusted `sslmode=require`, and static HTML is served by Cloudflare Pages/Nginx rather than Tomcat. Major-version upgrades are deferred to post-Stage 1 maintenance.

