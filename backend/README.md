# Makerly Backend

Spring Boot 3.5.15 + Spring AI 1.1.8 REST API for Makerly (Java 21, MySQL 8, Flyway, Qdrant, Gemini, Cloudinary, Razorpay).

## Prerequisites

- Java 21
- Docker (for local MySQL 8 and Qdrant)

Start local databases from the repository root:

```bash
docker compose up -d
```

## Environment Variables

Copy `.env.example` from the repository root to `.env` and configure:

| Variable | Purpose |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `dev` or `prod` |
| `PORT` | HTTP port (default `8080`, used by Render/Docker) |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | MySQL 8 JDBC URL and credentials |
| `JWT_SECRET` | HMAC-SHA256 signing key (>= 32 chars) |
| `COOKIE_SECURE` | `false` locally, `true` in HTTPS production |
| `CORS_ALLOWED_ORIGINS` | Comma-separated frontend URLs |
| `GEMINI_API_KEY` | Google Gemini API key for chat & embeddings |
| `QDRANT_HOST`, `QDRANT_PORT`, `QDRANT_API_KEY`, `QDRANT_USE_TLS` | Qdrant gRPC connection settings |
| `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` | Signed image upload keys |
| `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET` | Razorpay test-mode keys & webhook secret |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | SMTP settings for order & seller emails |
| `SUPPORT_EMAIL`, `SUPPORT_PHONE` | Fallback support contact for policy & chatbot |
| `POLICIES_DIR` | Path to policy markdown files (default `../docs/policies`) |
| `ADMIN_SEED_EMAIL`, `ADMIN_SEED_PASSWORD` | Optional initial admin bootstrap |

## Running Locally

```bash
cd backend
./mvnw spring-boot:run
```

- Health check: `GET http://localhost:8080/api/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## Running Tests

Tests run against an isolated H2 database in MySQL compatibility mode with mocked external gateways:

```bash
cd backend
./mvnw clean verify
```

## Production Docker Build

```bash
cd backend
docker build -t makerly-backend .
docker run -p 8080:8080 -e PORT=8080 --env-file ../.env makerly-backend
```

## Production Deploy Checklist

1. **MySQL 8 (e.g., Aiven):** Create database `makerly` and note JDBC URL, user, and password. Flyway runs `V1__init_schema.sql` and `V2__seed_categories.sql` automatically on startup.
2. **Qdrant (Qdrant Cloud):** Create a cluster, copy host, gRPC port (`6334`), TLS (`true`), and API key.
3. **Backend (Render Docker):** Deploy `backend/` using `backend/Dockerfile`, set `SPRING_PROFILES_ACTIVE=prod`, `COOKIE_SECURE=true`, `ADMIN_SEED_EMAIL`/`ADMIN_SEED_PASSWORD` for first boot, and all secrets.
4. **Frontend (Vercel):** Deploy frontend with the Render backend URL configured at build time.
5. **Update CORS:** Set `CORS_ALLOWED_ORIGINS` on Render to the deployed Vercel frontend URL and redeploy/restart.
6. **Run Policy Ingestion:** Log in as ADMIN (`POST /api/auth/login`) and run `POST /api/admin/chatbot/ingest` to index the policy documents from `docs/policies` into Qdrant.
7. **Smoke Test:** Run the checks below against the live backend.

## Smoke Test Script

```bash
BASE_URL="http://localhost:8080"

# 1. Health check
curl -fsS "$BASE_URL/api/health"

# 2. Public ranked feed
curl -fsS "$BASE_URL/api/feed?limit=5"

# 3. Login (replace with seeded/registered credentials)
curl -fsS -X POST "$BASE_URL/api/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@makerly.in","password":"ChangeMeAdmin123!"}'

# 4. Chatbot off-topic refusal
curl -fsS -X POST "$BASE_URL/api/chat" \
  -H "Content-Type: application/json" \
  -d '{"question":"What is the capital of France?"}'
```
