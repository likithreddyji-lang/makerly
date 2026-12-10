# Makerly Production Deployment Checklist

Follow these steps **in order**. Never paste real secrets into Git or documentation files — enter secrets only inside the hosting dashboards (Aiven, Qdrant Cloud, Render, and Vercel).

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

## Step 2: Qdrant Cloud (Vector Store with TLS)

1. Sign in to Qdrant Cloud and create a new cluster (free tier works).
2. Once **Healthy**, copy the **Cluster URL** (for example `https://abc123.aws.cloud.qdrant.io:6333`).
3. Strip `https://` and the `:6333` port — Spring AI connects over **gRPC port `6334` with TLS enabled**:
   - `QDRANT_HOST`: `<cluster-id>.<region>.aws.cloud.qdrant.io` (host only, no `https://`, no `:6333`)
   - `QDRANT_PORT`: `6334` (Qdrant Cloud gRPC port)
   - `QDRANT_USE_TLS`: `true`
   - `QDRANT_API_KEY`: API key created under **Data Access Control / API Keys** in Qdrant Cloud
   - `QDRANT_COLLECTION`: `makerly_policies`

---

## Step 3: Render Backend (Docker Web Service)

1. Push your Git repository to GitHub (when ready), then in Render click **New + -> Web Service** and select your repo.
2. Configure the service:
   - **Language / Runtime**: `Docker`
   - **Root Directory**: `backend`
   - **Dockerfile Path**: `./Dockerfile` (uses `PORT` automatically via `-Dserver.port=${PORT:-8080}` and sets `SPRING_PROFILES_ACTIVE=prod`)
3. Add **Environment Variables** in Render:

| Variable Name | Value / Format | Where It Comes From |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod` | Fixed value (disables Swagger, stack traces, and non-health Actuator endpoints; enforces `SameSite=None; Secure` cookies and strong admin password) |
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
| `QDRANT_HOST` | `<cluster-host-only>` | Step 2 (Qdrant Cloud Cluster URL host) |
| `QDRANT_PORT` | `6334` | Fixed gRPC port for Qdrant Cloud |
| `QDRANT_USE_TLS` | `true` | Fixed (TLS required for Qdrant Cloud) |
| `QDRANT_API_KEY` | `<qdrant-cloud-api-key>` | Step 2 (Qdrant Cloud API Keys) |
| `QDRANT_COLLECTION` | `makerly_policies` | Fixed collection name |
| `GEMINI_API_KEY` | `<your-gemini-api-key>` | Google AI Studio |
| `GEMINI_CHAT_MODEL` | `gemini-3.5-flash-lite` | Supported Gemini chat model |
| `GEMINI_EMBEDDING_MODEL` | `gemini-embedding-001` | Supported Gemini embedding model |
| `GEMINI_EMBEDDING_DIMENSIONS` | `3072` | Matches `gemini-embedding-001` & Qdrant collection |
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

> Note: Render injects `PORT` automatically at runtime; do not hardcode a different port unless Render asks.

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

## Step 6: Run Chatbot Policy Ingestion in Production

1. Open your Vercel frontend URL in a browser.
2. Sign in with your `ADMIN_EMAIL` and `ADMIN_PASSWORD` from Step 3.
3. Open **Admin** -> **Chatbot** tab and click **Run Chatbot Policy Ingestion**.
4. Confirm it reports indexing **5 policy files** (`5 chunks`) into Qdrant Cloud (`makerly_policies`).
   - *(Alternatively via API: `POST <RENDER_URL>/api/admin/chatbot/ingest` with header `Authorization: Bearer <adminAccessToken>`.)*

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
3. Open your Vercel URL in a normal browser tab, sign in, refresh the page (`F5`) to verify cross-site `SameSite=None; Secure` refresh cookie keeps you logged in, and ask the chatbot a policy question (e.g., `"What is the delivery charge?"`) and `"suppourt number"`.
