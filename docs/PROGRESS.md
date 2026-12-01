# Makerly Backend Build Progress

## Stage 0 — Project Files & Local Databases (Done)
- **Done:**
  - Created `docker-compose.yml` (MySQL 8 on `${MYSQL_PORT:-3307}`, Qdrant on `6333`/`6334`), `.gitignore`, `.env.example`, and root `README.md`.
  - Started `docker compose up -d` and verified both containers are running and healthy.
- **Decisions:**
  - Mapped Docker MySQL host port via `${MYSQL_PORT:-3307}:3306` and used `MYSQL_APP_USER` / `MYSQL_APP_PASSWORD` to avoid collisions with host MySQL/env vars.
  - Selected **Spring Boot 3.5.15** + **Spring AI 1.1.8** as an exact matched pair.

## Stage 1 — Spring Boot Setup & Flyway Migrations (Done)
- **Done:**
  - Created `/backend` Maven project (`pom.xml` with Java 21, Spring Boot 3.5.15, Spring AI 1.1.8, SpringDoc OpenAPI 2.8.17, JJWT 0.12.6, Flyway + MySQL, Spring Security, Validation, Actuator, Mail) and Maven wrapper (`./mvnw`).
  - Configured `application.yml`, `application-dev.yml`, `application-prod.yml`, and `application-test.yml` reading settings from environment variables.
  - Created `V1__init_schema.sql` for all 22 tables (`users`, `refresh_tokens`, `seller_profiles`, `maker_stories`, `categories`, `return_policy_defaults`, `products`, `product_media`, `product_views`, `likes`, `wishlist`, `cart_items`, `orders`, `order_items`, `payments`, `reviews`, `reports`, `collections`, `collection_products`, `notifications`, `chat_logs`, `audit_logs`) and `V2__seed_categories.sql` seeding starter categories (with food defaulting to non-returnable).
  - Implemented `/api/health`, `OpenApiConfig` (Swagger UI), `AppProperties`, and baseline `SecurityConfig`.
  - Verified `./mvnw test` passes and `dev` profile boots against local MySQL 8 and Qdrant with Flyway migrations applied and Swagger UI serving `/v3/api-docs` and `/swagger-ui/index.html`.
- **Next:**
  - Stage 2: Auth & security (register, login, refresh, logout, roles, BCrypt, JWT, httpOnly Secure refresh cookie, CORS allowlist, rate limit on login, global safe error handler, admin audit log helper, optional admin seed).
- **Decisions:**
  - Excluded Spring AI Google GenAI and Qdrant autoconfigurations in `application-test.yml` and used H2 in MySQL mode for fast deterministic test runs while verifying Flyway migrations directly against MySQL 8.
