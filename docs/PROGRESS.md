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
- **Done:**
  - Implemented `ProductLike`, `WishlistItem`, `ProductView`, repositories, and `ProductSignalProvider`.
  - Implemented `FeedRankingService` with normalized `0.40*sales + 0.25*rating + 0.15*likes + 0.20*freshness` (`exp(-ageDays/10.0)`), cursor-based pagination, and guaranteed >= 30% products younger than 14 days on every feed page.
  - Implemented `/api/feed`, `/api/products/search`, `/api/public/ranking-info`, `/api/products/{id}/like`, `/api/products/{id}/wishlist`, `/api/wishlist`, and `/api/products/{id}/view`.
  - Verified with `RankingAndFeedIntegrationTest` (7/7 tests passing).
- **Next:**
  - Stage 6: Cart, orders, gift mode, Razorpay order creation, payment and webhook signature verification, amounts computed on the server in paise.
- **Decisions:**
  - Encoded cursor offsets (`newOffset:oldOffset`) in URL-safe Base64 so the 30% new-products rule holds deterministically across every cursor page size without duplicates.
