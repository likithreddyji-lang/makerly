# Makerly Build Progress

## Backend Stages 0–10 (Done)
- **Done:** Docker Compose (MySQL 8 & Qdrant), Spring Boot 3.5.15 + Spring AI 1.1.8, Flyway schema (`V1__init_schema.sql`, `V2__seed_categories.sql`), JWT + httpOnly refresh cookie auth, seller approval & maker stories, categories & return policy defaults, products & Cloudinary signed upload limits, ranked cursor feed (30% new-products rule), cart/orders/Razorpay HMAC verification, reviews/reports/dashboard/collections, notifications (in-app, email, WhatsApp stub), AI chatbot (Qdrant RAG + MySQL tools + 5 DRAFT policies + guardrails), `./mvnw clean verify` (13 tests passing), `backend/Dockerfile`, `backend/README.md`, and local `.env` loading via `DotenvEnvironmentPostProcessor`.

---

## Frontend Stage 1 — Vite, React, TypeScript, Tailwind & i18n Setup (Done)
- **Done:**
  - Scaffolded `/frontend` with Vite 8, React 19, TypeScript, Tailwind CSS v4 (`@tailwindcss/vite`), React Router, TanStack Query, Axios (`withCredentials: true`), Lucide icons, Vitest + Testing Library, and `i18next` with English (`en`), Telugu (`te`), and Hindi (`hi`).
  - Created `frontend/.env.example` and `frontend/.env` (`VITE_API_URL=http://localhost:8080`).
  - Verified backend CORS allows `http://localhost:5173` with credentials.
  - Verified `npm run build` and `npm run lint` pass with 0 warnings/errors.

## Frontend Stage 2 — Layout, Navigation, Language Switcher & Auth (Done)
- **Done:**
  - Implemented `AuthProvider` + `useAuth` keeping access JWT strictly in memory and restoring sessions via `/api/auth/refresh` httpOnly cookie.
  - Built mobile-first `Layout` with sticky header, desktop nav, 5-tab mobile bottom nav, `LanguageSwitcher` (`EN` / `తెలుగు` / `हिन्दी`), notification & cart badges, and footer links.
  - Built `ProtectedRoute` (`BUYER`, `SELLER`, `ADMIN`), `LoadingState`/`EmptyState`/`ErrorState`, `LoginPage`, `RegisterPage`, and `NotificationsPage`.
  - Verified `npm run build` and `npm run lint` pass with 0 warnings/errors.

## Frontend Stage 3 — Ranked Scroll Feed & Festival Banner (Done)
- **Done:**
  - Built `ProductCard` (lazy Cloudinary-optimized photo, title, price in ₹, heart like button, seller name + verified badge, new arrival pill, quick Add to Cart).
  - Built `FeedSkeleton` and `FeedPage` using `useInfiniteQuery` cursor pagination (`/api/feed`) with `IntersectionObserver` infinite scroll + fallback button and active festival collection banner (`/api/collections/active`).
  - Verified `npm run build` and `npm run lint` pass with 0 warnings/errors.

## Frontend Stage 4 — Discovery, Product Detail, Reviews, Report & Wishlist (Done)
- **Done:**
  - Built `ExplorePage` (URL-synced search bar, category chips `/api/categories`, cursor-paginated `/api/products/search`).
  - Built `ProductDetailPage` (photo gallery, view recording, Maker Story link, Return Rule box, wishlist toggle, buyer reviews, listing report form).
  - Built `WishlistPage` and `CollectionDetailPage`.
  - Verified `npm run build` and `npm run lint` pass with 0 warnings/errors.

## Frontend Stage 5 — Cart, Gift Checkout, Razorpay & Orders (Done — Audited)
- **Audit Note (Resumed Session):** Verified `frontend/` Stages 1–5 compile (`tsc -b && vite build`) and lint (`oxlint`) cleanly with 0 warnings/errors. Stages 6–9 remain to be built.
- **Done:**
  - Built `CartPage` (`/cart`), `CheckoutPage` (`/checkout` with gift mode, gift message, Razorpay test checkout, and friendly missing-key fallback), `OrderSuccessPage`, `PackingSlipPage` (hiding prices in gift mode), and `MyOrdersPage` (`/orders`).
- **Next:**
  - All Backend (Stages 0–10) and Frontend (Stages 1–9) complete! Ready for deployment or optional live browser walkthrough.

## Frontend Stage 9 — Maker Story, Policy Pages, SEO, Accessibility & Tests (Done)
- **Done:**
  - Built `MakerStoryPage` (`/sellers/:sellerId/story`) displaying verified badge, place, craft type, story, and how-made details.
  - Built `HowRankingWorksPage` (`/how-ranking-works` wired to `/api/public/ranking-info`), `ReturnRefundPolicyPage` (`/return-policy`), `ContactGrievancePage` (`/contact` with placeholder Grievance Officer details), `TermsPage` (`/terms`), and `PrivacyPage` (`/privacy`).
  - Added `usePageTitle` hook updating document titles and meta descriptions, skip-to-content link and accessible landmarks/labels in `Layout`, and `vercel.json` SPA rewrites.
  - Added Vitest + Testing Library component tests in `src/test/AppComponents.test.tsx` (language switcher across `en`/`te`/`hi`, `ProductCard`, and `ChatbotWidget` off-topic refusal).
  - Verified `npm test` (3/3 passed), `npm run build` (0 errors), `npm run lint` (`oxlint` 0 warnings, 0 errors), and live integration of `npm run dev` (`http://localhost:5173`) against the running backend (`http://localhost:8080`).

## Frontend Stage 8 — Floating AI Chatbot Widget (Done)
- **Done:**
  - Built `ChatbotWidget` floating on all pages (`Layout`) using `POST /api/chat` with session ID, greeting, loading indicator, and friendly handling of rate limits (`429`) and missing AI configuration (`503`).
  - Verified `npm run build` and `npm run lint` pass with 0 warnings/errors.

## Frontend Stage 7 — Admin Area (Done)
- **Done:**
  - Built `AdminConsolePage` (`/admin`) with tabs for Sellers (approve/reject with reason), Products (approve/remove with reason), Reports queue (dismiss or resolve & remove product), Categories & Return Defaults, Festival Collections (create & view), and Chatbot RAG (policy ingestion trigger + recent chat logs).
  - Verified `npm run build` and `npm run lint` pass with 0 warnings/errors.

## Frontend Stage 6 — Seller Area (Done)
- **Done:**
  - Built `SellerPortalPage` (`/seller`) handling unapplied seller onboarding (with truthfulness declaration), `PENDING` status screen, `REJECTED` reapply flow, and approved seller workspace.
  - Built `SellerDashboardTab` (`/api/seller/dashboard`: views, likes, orders, revenue in ₹, per-product breakdown).
  - Built `SellerProductForm` (add & edit product, category-driven return-rule constraints, Cloudinary signed upload with 5-photo / 5 MB / JPG-PNG-WEBP checks, friendly missing-key fallback + URL input).
  - Built `MakerStoryEditor` (`/api/sellers/me/story`).
  - Verified `npm run build` and `npm run lint` pass with 0 warnings/errors.

---

## Production Deployment Prep (Stages 1–6)
- **Stage 1 — Docker & `prod` Profile Hardening (Done):**
  - Verified `backend/Dockerfile` (`eclipse-temurin:21`, reads `${PORT:-8080}`, `SPRING_PROFILES_ACTIVE=prod`) builds cleanly with `docker build`.
  - Confirmed `application.yml` & `application-prod.yml` read all settings from env vars, disable Swagger UI & `/v3/api-docs`, expose only `/actuator/health` (`show-details: never`), and never return stack traces.
- **Stage 2 — Hosted SSL MySQL & Qdrant Cloud (Done):**
  - Documented Aiven SSL JDBC URL format (`jdbc:mysql://<HOST>:<PORT>/<DATABASE>?sslMode=REQUIRED&serverTimezone=UTC`) and Qdrant Cloud TLS gRPC config (`QDRANT_HOST`, `QDRANT_PORT=6334`, `QDRANT_USE_TLS=true`, `QDRANT_API_KEY`, `QDRANT_COLLECTION`) in `.env.example` and verified `QdrantVectorStoreAutoConfiguration` wiring.
- **Stage 3 — Cross-Site Auth Cookies, Strict CORS & Vercel Routing (Done):**
  - Enforced `makerly.cookie.secure: true` (`SameSite=None; Secure; HttpOnly`) in `application-prod.yml` and strict `CORS_ALLOWED_ORIGINS` with credentials in `SecurityConfig.java`.
  - Verified `frontend/src/api/client.ts` reads `VITE_API_URL` and `frontend/vercel.json` rewrites SPA routes to `/index.html`.
- **Stage 4 — `docs/DEPLOY.md` Checklist (Done):**
  - Created step-by-step beginner guide covering Aiven MySQL, Qdrant Cloud, Render Docker backend, Vercel frontend, updating Render CORS with the Vercel URL + redeploying, running policy ingestion, and testing (with zero real secrets).
- **Stage 5 — `scripts/smoke-test.ps1` (Done):**
  - Created Windows PowerShell smoke test script taking `-BackendUrl` and printing `[PASS]` / `[FAIL]` for health check, public feed, admin login, and chatbot off-topic refusal.
- **Stage 6 — Verification & Local Commit (Done):**
  - Re-ran Maven test suite (`ProdSecurityAndAdminTest` including `SameSite=None; Secure` prod cookie verification) and committed locally without pushing.

---

## Production Vector Store Switch (`SimpleVectorStore` in `prod`, Qdrant in `dev`) (Done)
- **Done:**
  - Switched `prod` profile off Qdrant (`QdrantVectorStoreAutoConfiguration` excluded in `backend/src/main/resources/application-prod.yml`) and wired `ProdVectorStoreConfig` + `ClearableSimpleVectorStore` (in-memory Spring AI `SimpleVectorStore`).
  - Shared `PolicyDocumentLoader` across `QdrantPolicyVectorGateway`, `ProdVectorStoreConfig`, and `PolicyVectorStoreGenerator`.
  - Pre-generated `backend/src/main/resources/vector-store.json` (`5` files, `5` chunks, `gemini-embedding-001`, `3072` dims) via `scripts/generate-vector-store.ps1` so `prod` startup loads vectors with zero embedding API calls (and falls back to building from `docs/policies` if missing).
  - Kept admin ingestion (`POST /api/admin/chatbot/ingest`) working in both profiles (`ClearableSimpleVectorStore.clearAll()` + re-add in `prod`; Qdrant upsert in `dev`).
  - Updated `docs/DEPLOY.md` and `.env.example` to remove Qdrant from required `prod` settings and document when to regenerate `vector-store.json`.
  - Added `ProdVectorStoreTest` and verified all backend tests and live `prod`-mode chatbot responses (`What is your return policy?`, `How do I become a seller?`, and `What is the capital of France?`).

---

## TiDB Cloud Starter & 512 MB Container Tuning (Done)
- **Done:**
  - Updated `docs/DEPLOY.md`, `.env.example`, and `application-prod.yml` for **TiDB Cloud Starter** (`jdbc:mysql://<host>:4000/<database>?sslMode=VERIFY_IDENTITY`, `<prefix>.root` username, HikariCP pool sizing & `max-lifetime: 240000`).
  - Audited `V1__init_schema.sql`, `V2__seed_categories.sql`, and `ProductRepository.findLiveForFeed` (confirmed no `FULLTEXT`/`MATCH ... AGAINST` usage; noted Flyway `GET_LOCK` advisory-lock behavior on TiDB).
  - Updated `backend/Dockerfile` with 512 MB JVM flags (`JAVA_OPTS="-Xms128m -Xmx256m -XX:+UseSerialGC -Xss512k"`), `-Dserver.port=${PORT:-8080}`, and `dependency:resolve` for faster Render builds.
  - Fixed `DotenvEnvironmentPostProcessor` priority (`addAfter("systemEnvironment", ...)`) so real OS/PowerShell environment variables win over `.env`, verified by `DotenvPriorityUnitTest`, and created `scripts/run-against-tidb.ps1` for interactive local testing against TiDB Cloud Starter.
  - Hardened email delivery: added `MAIL_ENABLED` (default `false` in `prod`, `true` in `dev`), 5000 ms SMTP connect/read/write timeouts, async `@Async("mailTaskExecutor")` + `REQUIRES_NEW` delivery after commit via `AsyncEmailDispatcher`, graceful skip/failure logging without stack traces, and documented optional SMTP vars in `docs/DEPLOY.md` and `.env.example`.
