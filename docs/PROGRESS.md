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
- **Done:** Implemented `Category`, `ReturnPolicyDefault`, `Product`, `ProductMedia`, return rule validation, Cloudinary SHA-1 upload signing with limits, and admin product approval/removal.

## Stage 5 — Feed, Ranking, Search, Likes, Wishlist & Views (Done)
- **Done:** Implemented ranked cursor feed (`0.40*sales + 0.25*rating + 0.15*likes + 0.20*freshness`), 30% new-products rule, search, likes, wishlist, and views.

## Stage 6 — Cart, Orders, Gift Mode & Razorpay Payments (Done)
- **Done:** Implemented cart, checkout in paise, gift mode packing slip, Razorpay order creation, payment & webhook HMAC-SHA256 verification.

## Stage 7 — Reviews, Reports, Seller Dashboard & Festival Collections (Done)
- **Done:**
  - Implemented `Review` and `/api/products/{id}/reviews` (enforcing `DELIVERED` order prerequisite and one review per buyer per product).
  - Enriched `ProductSignalProvider` with real average ratings from `reviews`.
  - Implemented `Report` (`OPEN`, `REVIEWED`, `RESOLVED`, `DISMISSED`), `/api/products/{id}/report`, `/api/admin/reports`, and `/api/admin/reports/{id}/resolve` (with optional product removal + audit log).
  - Implemented `/api/seller/dashboard` returning total and per-product views, likes, orders, units sold, revenue in paise, and average rating.
  - Implemented `FestivalCollection`, `CollectionProduct`, `/api/collections/active`, `/api/collections/{slug}`, and `/api/admin/collections`.
  - Verified with `Stage7IntegrationTest` (9/9 tests passing).
- **Next:**
  - Stage 8: Notifications (in-app and email; WhatsApp only as a stub behind a channel interface).
- **Decisions:**
  - Used `OrderItemRepository` + `ProductSignalProvider` consistently so feed ranking and seller dashboard share the same sales, rating, likes, and views calculations.
