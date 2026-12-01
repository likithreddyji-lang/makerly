# Makerly Backend Build Progress

## Stage 0 — Project Files & Local Databases (Done)
- **Done:** Created `docker-compose.yml`, `.gitignore`, `.env.example`, and root `README.md`. Started and verified MySQL 8 and Qdrant containers.

## Stage 1 — Spring Boot Setup & Flyway Migrations (Done)
- **Done:** Initialized `/backend` (Java 21, Maven wrapper, Spring Boot 3.5.15 + Spring AI 1.1.8, Flyway `V1__init_schema.sql` and `V2__seed_categories.sql`, `dev`/`prod`/`test` profiles, `/api/health`, Swagger UI).

## Stage 2 — Auth & Security (Done)
- **Done:** Implemented `User`, `RefreshToken`, `AuditLog`, BCrypt, JWT access tokens, `httpOnly` refresh cookie rotation, CORS allowlist, login rate limiting, safe `GlobalExceptionHandler`, and `/api/auth/*`.

## Stage 3 — Sellers, Approval Flow, Verified Badge & Maker Stories (Done)
- **Done:** Implemented `SellerProfile`, `MakerStory`, `/api/sellers/*`, `/api/admin/sellers/*`, verified badge, and `SellerStatusChangedEvent`.

## Stage 4 — Categories, Return Policy Defaults, Products, Media & Cloudinary Signing (Done)
- **Done:**
  - Implemented `Category`, `ReturnPolicyDefault`, `Product`, `ProductMedia` (`IMAGE`/`VIDEO` enum ready for future reels, V1 enforces `IMAGE` only and max 5 images).
  - Implemented `/api/categories` (public), `/api/admin/categories` & `/api/admin/categories/{id}/return-defaults` (admin).
  - Implemented `/api/seller/products` (create, update own product, list own products) with strict return rule validation against category defaults/max days (food categories non-returnable).
  - Implemented `/api/admin/products` (list, approve to `LIVE`, remove to `REMOVED` with audit log) and public `/api/products/{id}` (only `LIVE` visible publicly).
  - Implemented `/api/uploads/sign` generating Cloudinary SHA-1 upload signatures with `jpg,jpeg,png,webp` and 5 MB limits and clear config errors if keys are missing.
  - Verified with `ProductCatalogIntegrationTest` (6/6 tests passing).
- **Next:**
  - Stage 5: Feed with cursor pagination and the ranking formula (including the 30 percent new-products rule), search, likes, wishlist, views.
- **Decisions:**
  - Stored product prices as `long pricePaise` across entities and DTOs so no floating-point currency rounding occurs.
