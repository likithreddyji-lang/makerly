# Makerly Production Deployment Checklist

Follow these steps **in order**. Never paste real secrets into Git or documentation files — enter secrets only inside the hosting dashboards (Aiven, Render, and Vercel).

> **Important (`prod` Vector Store):** Production does **not** use Qdrant. In the `prod` profile, the backend loads pre-embedded policy chunks into an in-memory Spring AI `SimpleVectorStore` from `backend/src/main/resources/vector-store.json` (so startup makes zero embedding API calls). **Every time you change any file in `docs/policies/`, regenerate `backend/src/main/resources/vector-store.json` locally before deploying**, commit it, and redeploy Render.

---

## Step 1: Aiven MySQL (Hosted Database with SSL)

1. Sign in to Aiven Console and create a new **MySQL 8** service (choose a free/hobby plan and region close to your Render region).
2. Wait until the service status is **Running**, then open the service **Overview** tab and copy the connection details.
3. Exact JDBC URL format required by Spring Boot (`mysql-connector-j`):
   ```text
   jdbc:mysql://<HOST>:<PORT>/<DATABASE>?sslMode=REQUIRED&serverTimezone=UTC
   ```
   Example pattern (replace placeholders with your Aiven values; Aiven's default database is usually `defaultdb`):
   ```text
   jdbc:mysql://mysql-xxxx.aivencloud.com:12345/defaultdb?sslMode=REQUIRED&serverTimezone=UTC
   ```
   > Why `sslMode=REQUIRED`? It enforces TLS encryption with Aiven MySQL without failing if the container's default truststore does not include Aiven's custom CA bundle.
4. Save these values for Step 3:
   - `DB_URL`: `jdbc:mysql://<AIVEN_HOST>:<AIVEN_PORT>/<AIVEN_DATABASE>?sslMode=REQUIRED&serverTimezone=UTC` (from Aiven Overview)
   - `DB_USERNAME`: Aiven `User` (usually `avnadmin`)
   - `DB_PASSWORD`: Aiven `Password`

---

## Step 2: Prepare Pre-Embedded Policy Store (`vector-store.json`)

Production reads policy embeddings from `backend/src/main/resources/vector-store.json` via `SimpleVectorStore` (no Qdrant server or Qdrant Cloud required).

1. **When to regenerate:** You **must** regenerate `backend/src/main/resources/vector-store.json` locally **every time you edit, add, or remove a policy file in `docs/policies/`**.
2. Also copy any updated policy markdown files to `backend/src/main/resources/policies/` if deploying outside the full repo root, then run (with `GEMINI_API_KEY` set in `.env` or environment):
   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts/generate-vector-store.ps1
   ```
3. Commit the updated `backend/src/main/resources/vector-store.json` so Render packages it inside the Docker image.
   > If `vector-store.json` is missing at `prod` startup, the backend automatically builds the in-memory `SimpleVectorStore` from policy files using `GEMINI_API_KEY` (`gemini-embedding-001`).

---

## Step 3: Render Backend (Docker Web Service)

1. Push your Git repository to GitHub (when ready), then in Render click **New + -> Web Service** and select your repo.
2. Configure the service:
   - **Language / Runtime**: `Docker`
   - **Root Directory**: `backend`
   - **Dockerfile Path**: `./Dockerfile` (uses `PORT` automatically via `-Dserver.port=${PORT:-8080}` and sets `SPRING_PROFILES_ACTIVE=prod`)
3. Add **Environment Variables** in Render (note: **no `QDRANT_*` variables are required in `prod`**):

| Variable Name | Value / Format | Where It Comes From |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod` | Fixed value (switches vector store to in-memory `SimpleVectorStore`, disables Swagger & non-health Actuator endpoints, hides stack traces, enforces `SameSite=None; Secure` cookies and strong admin password) |
| `DB_URL` | `jdbc:mysql://<HOST>:<PORT>/<DATABASE>?sslMode=REQUIRED&serverTimezone=UTC` | Step 1 (Aiven MySQL Overview) |
| `DB_USERNAME` | `<aiven-user>` | Step 1 (Aiven MySQL Overview) |
| `DB_PASSWORD` | `<aiven-password>` | Step 1 (Aiven MySQL Overview) |
| `JWT_SECRET` | Random 64-char hex/string secret | Generate locally (e.g. OpenSSL / PowerShell random hex) |
| `JWT_ACCESS_EXPIRATION_MS` | `900000` | Fixed (15 minutes) |
| `JWT_REFRESH_EXPIRATION_MS` | `604800000` | Fixed (7 days) |
| `ADMIN_EMAIL` | `<your-admin-email>` | Your chosen admin login email |
| `ADMIN_PASSWORD` | `<strong-password-12-plus-chars>` | Your chosen admin password (must be **>= 12 characters** and **not** `ChangeMeAdmin123!`, otherwise `prod` refuses to start) |
| `COOKIE_SECURE` | `true` | Fixed for HTTPS cross-site cookies |
| `CORS_ALLOWED_ORIGINS` | `https://placeholder.vercel.app` | Temporary placeholder; update with real Vercel URL in **Step 5** |
| `GEMINI_API_KEY` | `<your-gemini-api-key>` | Google AI Studio |
| `GEMINI_CHAT_MODEL` | `gemini-3.5-flash-lite` | Supported Gemini chat model |
| `GEMINI_EMBEDDING_MODEL` | `gemini-embedding-001` | Supported Gemini embedding model (used for search queries & admin rebuilds) |
| `GEMINI_EMBEDDING_DIMENSIONS` | `3072` | Matches `gemini-embedding-001` & `vector-store.json` |
| `AI_SIMILARITY_THRESHOLD` | `0.50` | Cosine similarity cutoff for policy RAG |
| `CLOUDINARY_CLOUD_NAME` | `<cloud-name>` | Cloudinary Dashboard |
| `CLOUDINARY_API_KEY` | `<cloudinary-api-key>` | Cloudinary Dashboard |
| `CLOUDINARY_API_SECRET` | `<cloudinary-api-secret>` | Cloudinary Dashboard |
| `RAZORPAY_KEY_ID` | `<rzp_test_or_live_key_id>` | Razorpay Dashboard -> API Keys |
| `RAZORPAY_KEY_SECRET` | `<razorpay-key-secret>` | Razorpay Dashboard -> API Keys |
| `RAZORPAY_WEBHOOK_SECRET` | `<razorpay-webhook-secret>` | Razorpay Dashboard -> Webhooks |
| `MAIL_HOST` | `<smtp-host>` | Your SMTP provider (e.g., Resend / Brevo / Gmail SMTP) |
| `MAIL_PORT` | `587` | Your SMTP provider TLS port |
| `MAIL_USERNAME` | `<smtp-username>` | Your SMTP provider |
| `MAIL_PASSWORD` | `<smtp-password>` | Your SMTP provider |
| `MAIL_FROM` | `<sender-email>` | Your verified sender address |
| `SUPPORT_EMAIL` | `<support-email>` | Your Makerly support email |
| `SUPPORT_PHONE` | `<support-phone>` | Your Makerly support phone number |

> Note: Render injects `PORT` automatically at runtime; do not hardcode a different port unless Render asks. `QDRANT_*` variables are **dev-only** and unused in `prod`.

4. Deploy and copy your Render backend URL (for example `https://makerly-backend.onrender.com`). Check `<RENDER_URL>/api/health` returns `{"status":"UP","database":"UP"}`.

---

## Step 4: Vercel Frontend

1. Sign in to Vercel -> **Add New -> Project** and import your Git repository.
2. Configure Build & Root settings:
   - **Framework Preset**: `Vite`
   - **Root Directory**: `frontend`
   - `frontend/vercel.json` is already included so refreshes on deep routes like `/orders` or `/admin` rewrite cleanly to `/index.html`.
3. Add **Environment Variable** in Vercel (available at build time):

| Variable Name | Value / Format | Where It Comes From |
| --- | --- | --- |
| `VITE_API_URL` | `https://makerly-backend.onrender.com` | Step 3 (your Render backend HTTPS URL, **no trailing slash**) |

4. Deploy and copy your real Vercel URL (for example `https://makerly-web.vercel.app`).

---

## Step 5: Update CORS on Render & Redeploy

1. Open your Render backend service -> **Environment**.
2. Set `CORS_ALLOWED_ORIGINS` to your exact Vercel URL from Step 4 (no trailing slash):
   - `CORS_ALLOWED_ORIGINS`: `https://makerly-web.vercel.app` (from Step 4 Vercel dashboard)
3. Click **Save Changes** and trigger **Manual Deploy -> Deploy latest commit** (or allow Render's auto-redeploy on env change) so the backend picks up the exact frontend origin.

---

## Step 6: Run or Verify Chatbot Policy Ingestion in Production

In `prod`, startup already pre-loaded `vector-store.json` into memory. To verify or rebuild the in-memory `SimpleVectorStore` live at runtime:

1. Open your Vercel frontend URL in a browser and sign in with `ADMIN_EMAIL` / `ADMIN_PASSWORD`.
2. Open **Admin** -> **Chatbot** tab and click **Run Chatbot Policy Ingestion**.
3. Confirm it reports rebuilding the in-memory store with **5 policy files** (`5 chunks`).
   - *(Remember: live in-memory rebuilds stay active until the container restarts. For permanent updates across restarts, regenerate `backend/src/main/resources/vector-store.json` with `scripts/generate-vector-store.ps1` and redeploy.)*

---

## Step 7: Test Production Deployment

1. Run the automated smoke test from PowerShell on Windows (pass your Render URL and admin credentials when prompted or via `$env:ADMIN_EMAIL` / `$env:ADMIN_PASSWORD`):
   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts/smoke-test.ps1 -BackendUrl "https://makerly-backend.onrender.com"
   ```
2. Verify all 4 smoke checks print `[PASS]`:
   - Health endpoint (`GET /api/health`)
   - Public feed (`GET /api/feed`)
   - Admin login (`POST /api/auth/login` returning token and `makerly_refresh` cookie)
   - Off-topic chatbot refusal (`POST /api/chat` refusing `"What is the capital of France?"`)
3. Open your Vercel URL in a normal browser tab, sign in, refresh the page (`F5`) to verify cross-site `SameSite=None; Secure` refresh cookie keeps you logged in, and test the chatbot with `"What is your return policy?"`, `"How do I become a seller?"`, and `"What is the capital of France?"`.
