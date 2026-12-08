# Makerly Backend Build Progress

## Stage 0 — Project Files & Local Databases (Done)
- **Done:** Created `docker-compose.yml` (MySQL 8 & Qdrant), `.gitignore`, `.env.example`, and root `README.md`. Started and verified both containers.

## Stage 1 — Spring Boot Setup & Flyway Migrations (Done)
- **Done:** Initialized `/backend` (Java 21, Maven wrapper, Spring Boot 3.5.15 + Spring AI 1.1.8, Flyway `V1__init_schema.sql` & `V2__seed_categories.sql`, `dev`/`prod`/`test` profiles, `/api/health`, Swagger UI).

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
- **Done:** Created 5 DRAFT policy files in `docs/policies/`, implemented Qdrant policy RAG, MySQL tools (`listCategories`, `getTopProducts`, `getProductReturnRule`), strict guardrails, off-topic refusal, 10 msg/min rate limit, chat logs, and admin ingestion endpoint.

## Stage 10 — Hardening, Tests, Dockerfile & Backend README (Done)
- **Done:**
  - Added `MissingConfigUnitTest` verifying clear `ConfigurationException` messages when Cloudinary, Razorpay, or Gemini keys are missing.
  - Added classpath fallback (`classpath:policies/*.md`) in `QdrantPolicyVectorGateway` and bundled policy files so standalone Docker builds work seamlessly while local edits in `docs/policies` take precedence.
  - Created multi-stage production `backend/Dockerfile` reading the `PORT` environment variable.
  - Created `backend/README.md` with setup, environment variables, Docker instructions, deploy checklist, and smoke test script.
  - Verified `./mvnw clean verify` passes all **13 tests** with 0 failures/errors/skipped.
  - Verified live startup against local Docker MySQL 8 and Qdrant (`dev` profile, Hibernate `ddl-auto: validate` green, `/api/health` UP, Swagger UI HTTP 200 with 56 OpenAPI paths, `/api/categories`, `/api/feed`, `/api/auth/register` + `/api/auth/login`, and `/api/chat` off-topic refusal).
- **Next:**
  - Frontend Stage 1–9 in `/frontend`.
- **Decisions:**
  - Used multi-stage `eclipse-temurin:21-jdk-jammy` -> `eclipse-temurin:21-jre-jammy` Docker image running as non-root user and honoring `${PORT:-8080}`.

---

## Frontend Stage 1 — Vite, React, TypeScript, Tailwind & i18n Setup (Done)
- **Done:**
  - Scaffolded `/frontend` with Vite 8, React 19, TypeScript, Tailwind CSS v4 (`@tailwindcss/vite`), React Router, TanStack Query, Axios, Lucide icons, Vitest + Testing Library, and `i18next` with English (`en`), Telugu (`te`), and Hindi (`hi`).
  - Created `frontend/.env.example` and `frontend/.env` (`VITE_API_URL=http://localhost:8080`).
  - Verified live backend CORS allows `http://localhost:5173` with credentials (`Access-Control-Allow-Credentials: true`).
  - Built Axios client with in-memory JWT storage, `withCredentials: true`, and automatic `/api/auth/refresh` retry interceptor.
  - Verified `npm run build` and `npm run lint` pass with 0 errors.
- **Next:**
  - Frontend Stage 3: Instagram-style ranked feed with cursor infinite scroll, skeletons, empty/error states, and active festival collection banner.
- **Decisions:**
  - Used `erasableSyntaxOnly`-compatible TypeScript types matching backend OpenAPI schemas (`/v3/api-docs`).

## Frontend Stage 2 — Layout, Navigation, Language Switcher & Auth (Done)
- **Done:**
  - Implemented `AuthProvider` + `useAuth` keeping access JWT strictly in memory and restoring sessions via the `httpOnly` `/api/auth/refresh` cookie.
  - Built mobile-first `Layout` with sticky header, desktop nav, 5-tab mobile bottom nav, `LanguageSwitcher` (`EN` / `తెలుగు` / `हिन्दी`), notification & cart badges, and footer links.
  - Built `ProtectedRoute` with role checks (`BUYER`, `SELLER`, `ADMIN`), reusable `LoadingState`/`EmptyState`/`ErrorState`, `LoginPage`, `RegisterPage`, and `NotificationsPage`.
  - Verified `npm run build` and `npm run lint` pass with 0 warnings and 0 errors.

## Frontend Stage 5 — Cart, Gift Checkout, Razorpay & Orders (Done — Audited)
- **Audit Note (Resumed Session):** Verified `frontend/` Stages 1–5 build (`vite build`) and lint (`oxlint`) cleanly with 0 warnings/errors. Stages 6–9 remain to be built.
- **Done:**
  - Built `CartPage` (`/cart`) with quantity controls, item removal, return-rule reminder per line, and server-computed subtotal/shipping/total in paise.
  - Built `CheckoutPage` (`/checkout`) with delivery address, Gift Mode toggle & gift message, Razorpay test checkout script integration, and friendly missing-key banner when Razorpay test keys are unconfigured.
  - Built `OrderSuccessPage` (`/orders/:id/success`), `PackingSlipPage` (`/orders/:id/packing-slip` hiding prices in gift mode), and `MyOrdersPage` (`/orders`).
  - Verified `npm run build` and `npm run lint` pass with 0 warnings and 0 errors.
- **Next:**
  - Frontend Stage 6: Seller area (application with declaration, pending/rejected status screen, add/edit product with Cloudinary signed upload + friendly missing-key fallback, return-rule fields, my products, dashboard stats, maker story editor).

## Frontend Stage 3 — Ranked Scroll Feed & Festival Banner (Done)
- **Done:**
  - Built `ProductCard` with lazy-loaded Cloudinary-optimized photos, title, price in ₹, heart like toggle, seller name + verified badge, new arrival pill, and quick Add to Cart.
  - Built `FeedSkeleton` loaders and `FeedPage` using `useInfiniteQuery` cursor pagination (`/api/feed`) with `IntersectionObserver` infinite scroll + fallback button, empty/error states, and active festival collection banner (`/api/collections/active`).
  - Verified `npm run build` and `npm run lint` pass with 0 warnings and 0 errors.

## Frontend Stage 5 — Cart, Gift Checkout, Razorpay & Orders (Done — Audited)
- **Audit Note (Resumed Session):** Verified `frontend/` Stages 1–5 build (`vite build`) and lint (`oxlint`) cleanly with 0 warnings/errors. Stages 6–9 remain to be built.
- **Done:**
  - Built `CartPage` (`/cart`) with quantity controls, item removal, return-rule reminder per line, and server-computed subtotal/shipping/total in paise.
  - Built `CheckoutPage` (`/checkout`) with delivery address, Gift Mode toggle & gift message, Razorpay test checkout script integration, and friendly missing-key banner when Razorpay test keys are unconfigured.
  - Built `OrderSuccessPage` (`/orders/:id/success`), `PackingSlipPage` (`/orders/:id/packing-slip` hiding prices in gift mode), and `MyOrdersPage` (`/orders`).
  - Verified `npm run build` and `npm run lint` pass with 0 warnings and 0 errors.
- **Next:**
  - Frontend Stage 6: Seller area (application with declaration, pending/rejected status screen, add/edit product with Cloudinary signed upload + friendly missing-key fallback, return-rule fields, my products, dashboard stats, maker story editor).
- **Next:**
  - Frontend Stage 5: Cart, checkout with gift mode, Razorpay test checkout (friendly missing-key fallback), order success, my orders, and packing slip.

## Frontend Stage 4 — Discovery, Product Detail, Reviews, Report & Wishlist (Done)
- **Done:**
  - Built `ExplorePage` with URL-synced search bar, scrollable category chips (`/api/categories`), cursor-paginated `/api/products/search`, skeletons, empty/error states.
  - Built `ProductDetailPage` with photo gallery, view recording, Maker Story link, Return Rule box (`returnable`, `returnWindowDays`, `returnConditions`), wishlist toggle, buyer reviews form/list, and listing report form.
  - Built `WishlistPage` and `CollectionDetailPage`.
  - Verified `npm run build` and `npm run lint` pass with 0 warnings and 0 errors.

## Frontend Stage 5 — Cart, Gift Checkout, Razorpay & Orders (Done — Audited)
- **Audit Note (Resumed Session):** Verified `frontend/` Stages 1–5 build (`vite build`) and lint (`oxlint`) cleanly with 0 warnings/errors. Stages 6–9 remain to be built.
- **Done:**
  - Built `CartPage` (`/cart`) with quantity controls, item removal, return-rule reminder per line, and server-computed subtotal/shipping/total in paise.
  - Built `CheckoutPage` (`/checkout`) with delivery address, Gift Mode toggle & gift message, Razorpay test checkout script integration, and friendly missing-key banner when Razorpay test keys are unconfigured.
  - Built `OrderSuccessPage` (`/orders/:id/success`), `PackingSlipPage` (`/orders/:id/packing-slip` hiding prices in gift mode), and `MyOrdersPage` (`/orders`).
  - Verified `npm run build` and `npm run lint` pass with 0 warnings and 0 errors.
- **Next:**
  - Frontend Stage 6: Seller area (application with declaration, pending/rejected status screen, add/edit product with Cloudinary signed upload + friendly missing-key fallback, return-rule fields, my products, dashboard stats, maker story editor).
