# Makerly Backend Build Progress

## Stage 0 — Project Files & Local Databases (Done)
- **Done:**
  - Created `docker-compose.yml` with MySQL 8 (`mysql:8.0`) and Qdrant (`qdrant/qdrant:latest`).
  - Created `.gitignore` ignoring `.env`, `.env.*` (except `.env.example`), `target/`, `node_modules/`, IDE/build artifacts.
  - Created `.env.example` documenting all required environment variables (DB, JWT/cookies, CORS, Gemini, Qdrant, Cloudinary, Razorpay test keys, SMTP mail, support contact, optional admin seed).
  - Created root `README.md` with local database setup and verification steps.
  - Started `docker compose up -d` and verified `makerly-mysql` (healthy, `mysqld is alive`) and `makerly-qdrant` (REST `6333` & gRPC `6334`).
- **Next:**
  - Stage 1: Spring Boot setup in `/backend` (Java 21, Maven wrapper, Spring Boot 3.5.15 + Spring AI 1.1.8, Flyway migration for all tables, `dev` and `prod` profiles, env-driven config, `/api/health`, Swagger UI).
- **Decisions:**
  - Mapped Docker MySQL host port via `${MYSQL_PORT:-3307}:3306` so it does not conflict with an existing local `mysqld` on port `3306`.
  - Used `MYSQL_APP_USER` / `MYSQL_APP_PASSWORD` defaults in `docker-compose.yml` so host `DB_USERNAME=root` env variables do not break MySQL entrypoint user creation.
  - Selected **Spring Boot 3.5.15** + **Spring AI 1.1.8** (`spring-ai-starter-model-google-genai`, `spring-ai-starter-model-google-genai-embedding`, `spring-ai-starter-vector-store-qdrant`) as an exact matched version pair.
