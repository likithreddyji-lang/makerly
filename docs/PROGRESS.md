# Makerly Backend Build Progress

## Stage 0 — Project Files & Local Databases (Done)
- **Done:** Created `docker-compose.yml`, `.gitignore`, `.env.example`, and root `README.md`. Started and verified MySQL 8 and Qdrant containers.

## Stage 1 — Spring Boot Setup & Flyway Migrations (Done)
- **Done:** Initialized `/backend` (Java 21, Maven wrapper, Spring Boot 3.5.15 + Spring AI 1.1.8, Flyway `V1__init_schema.sql` and `V2__seed_categories.sql`, `dev`/`prod`/`test` profiles, `/api/health`, Swagger UI).

## Stage 2 — Auth & Security (Done)
- **Done:**
  - Implemented `User`, `RefreshToken`, `AuditLog` entities, repositories, and `AuditLogService`.
  - Implemented BCrypt password hashing, `JwtService` (short-lived HS256 access tokens), opaque refresh token rotation stored as SHA-256 hashes in `refresh_tokens` and delivered via `httpOnly` `SameSite` cookie (`Secure` controlled by `COOKIE_SECURE`).
  - Configured CORS allowlist (`CORS_ALLOWED_ORIGINS`), role checks (`BUYER`, `SELLER`, `ADMIN`), `SlidingWindowRateLimiter` on `/api/auth/login` (10 attempts/min), `GlobalExceptionHandler` returning safe `ApiError` responses without stack traces, and optional `AdminInitializer` from env vars.
  - Added `/api/auth/register`, `/api/auth/login`, `/api/auth/refresh`, `/api/auth/logout`, `/api/auth/me`.
  - Verified with `AuthIntegrationTest` (4/4 tests passing).
- **Next:**
  - Stage 3: Sellers, approval flow, verified badge, maker stories.
- **Decisions:**
  - Self-registration always assigns `Role.BUYER` so privilege escalation is prevented; seller role is granted upon admin approval of a seller application.
  - Refresh cookie uses `SameSite=None; Secure=true` when `COOKIE_SECURE=true` (cross-site prod deployment) and `SameSite=Lax` in local dev.
