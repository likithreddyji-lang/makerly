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
- **Done:** Implemented verified-buyer reviews, user reports & admin moderation queue, seller dashboard stats, and active festival collections.

## Stage 8 — Notifications (Done)
- **Done:**
  - Implemented `Notification`, `NotificationChannel` (`IN_APP`, `EMAIL`, `WHATSAPP`), `NotificationStatus`, and `NotificationSender` channel interface.
  - Implemented `InAppNotificationSender`, `EmailNotificationSender` (via `JavaMailSender` with graceful fallback logging), and `WhatsAppNotificationSender` stub (disabled behind the same interface).
  - Implemented `NotificationService` listening to `SellerStatusChangedEvent` and `OrderStatusChangedEvent` (order placed, shipped, delivered).
  - Added `/api/notifications`, `/api/notifications/{id}/read`, and `/api/notifications/read-all`.
  - Verified with `NotificationIntegrationTest` (10/10 tests passing).
- **Next:**
  - Stage 9: AI chatbot (policy RAG from Qdrant, tools for categories, top products and per-product return rules from MySQL, strict guardrails, refusal of off-topic, rate limit, chat logs, 5 DRAFT policy files in `docs/policies`, admin ingestion endpoint).
- **Decisions:**
  - Email delivery failures are caught and logged into `notifications` with `status = FAILED` so transient SMTP issues never roll back order checkout or seller approval transactions.
