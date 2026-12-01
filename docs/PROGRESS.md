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
- **Done:** Implemented `Notification`, `NotificationSender` (`InAppNotificationSender`, `EmailNotificationSender`, and disabled `WhatsAppNotificationSender` stub) reacting to seller & order status events.

## Stage 9 — AI Chatbot & Policy RAG (Done)
- **Done:**
  - Created 5 DRAFT policy markdown files in `docs/policies/` (`01-shipping-policy.md` through `05-support-and-grievance.md`).
  - Implemented `ChatLog`, `ChatIntent`, `ChatLogRepository`, `MakerlyChatTools` (`listCategories`, `getTopProducts`, `getProductReturnRule` live from MySQL), `QdrantPolicyVectorGateway` (zero PII in Qdrant), `SpringAiChatbotLlmGateway` (Gemini via Spring AI `ChatClient`), and `ChatbotService`.
  - Enforced strict guardrails: prompt-injection & off-topic refusal (`"I can only help with questions about Makerly."`), similarity threshold fallback showing support contact, 10 messages/min rate limit, and `chat_logs` persistence.
  - Added `POST /api/chat`, `POST /api/admin/chatbot/ingest`, and `GET /api/admin/chatbot/logs`.
  - Verified with `ChatbotIntegrationTest` and `PolicyIngestionUnitTest` (12/12 tests passing).
- **Next:**
  - Stage 10: Final verification tests, production `Dockerfile` reading `PORT`, and `backend/README.md`, plus live startup verification against MySQL 8 and Qdrant with Swagger UI listing all endpoints.
- **Decisions:**
  - Isolated Qdrant and Gemini behind `PolicyVectorGateway` and `ChatbotLlmGateway` so missing API keys throw explicit `ConfigurationException` messages in runtime while test suites run deterministically with mocks.
