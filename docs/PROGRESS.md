# Makerly Backend Build Progress

## Stage 0 — Project Files & Local Databases (Done)
- **Done:** Created `docker-compose.yml`, `.gitignore`, `.env.example`, and root `README.md`. Started and verified MySQL 8 and Qdrant containers.

## Stage 1 — Spring Boot Setup & Flyway Migrations (Done)
- **Done:** Initialized `/backend` (Java 21, Maven wrapper, Spring Boot 3.5.15 + Spring AI 1.1.8, Flyway `V1__init_schema.sql` and `V2__seed_categories.sql`, `dev`/`prod`/`test` profiles, `/api/health`, Swagger UI).

## Stage 2 — Auth & Security (Done)
- **Done:** Implemented `User`, `RefreshToken`, `AuditLog`, BCrypt, JWT access tokens, `httpOnly` refresh cookie rotation, CORS allowlist, login rate limiting, safe `GlobalExceptionHandler`, and `/api/auth/*`.

## Stage 3 — Sellers, Approval Flow, Verified Badge & Maker Stories (Done)
- **Done:**
  - Implemented `SellerProfile`, `SellerStatus` (`PENDING`, `APPROVED`, `REJECTED`), `MakerStory`, repositories, DTOs, and `SellerStatusChangedEvent`.
  - Implemented `/api/sellers/apply` (requiring `declarationAccepted == true`), `/api/sellers/me`, `/api/sellers/me/story`, public `/api/sellers/{id}` and `/api/sellers/{id}/story`.
  - Implemented `/api/admin/sellers` (list, approve -> sets `verified = true` + upgrades role to `SELLER` + audit log, reject with reason + audit log).
  - Verified end-to-end with `SellerApprovalIntegrationTest` (5/5 tests passing).
- **Next:**
  - Stage 4: Categories, return policy defaults, products, product media, Cloudinary signed uploads with limits, admin product approval, return rule validation.
- **Decisions:**
  - Published `SellerStatusChangedEvent` via Spring `ApplicationEventPublisher` on approval/rejection so Stage 8 notifications decouple cleanly from `SellerService`.
