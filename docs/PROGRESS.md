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
- **Done:**
  - Implemented `CartItem`, `Order`, `OrderItem`, `Payment`, `OrderStatus`, `PaymentStatus`, and `OrderStatusChangedEvent`.
  - Implemented `/api/cart/*`, `/api/orders/checkout` (server-side integer paise totals, return-rule snapshots, gift mode flag/message), `/api/orders/{id}/packing-slip` (omits prices when `isGift=true`), `/api/seller/orders/{id}/status`.
  - Implemented `RazorpayGateway` (`HttpRazorpayGateway`), `RazorpaySignatureVerifier` (constant-time HMAC-SHA256 for payment and webhook signatures), `/api/payments/verify` (persists `PAYMENT_FAILED` via `noRollbackFor` on invalid signature and never creates a paid order), and `/api/payments/webhook`.
  - Enriched `ProductSignalProvider` with real paid sales counts.
  - Verified with `OrderAndPaymentIntegrationTest` (8/8 tests passing).
- **Next:**
  - Stage 7: Reviews, reports with admin queue, seller dashboard stats, festival collections.
- **Decisions:**
  - Used `@Transactional(noRollbackFor = BadRequestException.class)` on `OrderService.verifyPayment` so invalid-signature attempts persist `PAYMENT_FAILED` while returning HTTP 400.
