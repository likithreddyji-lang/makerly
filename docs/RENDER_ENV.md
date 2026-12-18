Makerly Render Environment Variables Guide

This guide explains every variable in docs/render.env.template. Replace every PASTE_YOUR_VALUE_HERE placeholder inside Render's Environment tab (never commit real secrets). Do not add PORT (Render injects PORT automatically), and do not add QDRANT_* variables (production uses in-memory SimpleVectorStore from vector-store.json instead of Qdrant).

Runtime and JVM

1. SPRING_PROFILES_ACTIVE
   - Status: Required (pre-filled in template)
   - Where to get: Fixed configuration value
   - Format: prod

2. JAVA_TOOL_OPTIONS
   - Status: Optional (pre-filled for a 512 MB free Render instance)
   - Where to get: Pre-filled tuning flags matching backend/Dockerfile
   - Format: -Xms128m -Xmx256m -XX:+UseSerialGC -Xss512k

Database (TiDB Cloud Starter)

3. DB_URL
   - Status: Required
   - Where to get: TiDB Cloud cluster Connect dialog (Java / JDBC)
   - Format: jdbc:mysql://<host>:4000/<database>?sslMode=VERIFY_IDENTITY

4. DB_USERNAME
   - Status: Required
   - Where to get: TiDB Cloud cluster Connect dialog
   - Format: <prefix>.root (for example a 6-8 character cluster prefix followed by .root)

5. DB_PASSWORD
   - Status: Required
   - Where to get: TiDB Cloud cluster Connect dialog (generated root password)
   - Format: Plain password string

Auth, Admin, CORS, and Cookies

6. JWT_SECRET
   - Status: Required
   - Where to get: Generate locally using OpenSSL or PowerShell random bytes
   - Format: Random secret string at least 32 characters long (64-character hex recommended; do not reuse dev secret)

7. JWT_ACCESS_EXPIRATION_MS
   - Status: Optional (pre-filled with default)
   - Where to get: Fixed duration in milliseconds
   - Format: Integer milliseconds (900000 equals 15 minutes)

8. JWT_REFRESH_EXPIRATION_MS
   - Status: Optional (pre-filled with default)
   - Where to get: Fixed duration in milliseconds
   - Format: Integer milliseconds (604800000 equals 7 days)

9. ADMIN_EMAIL
   - Status: Required in prod
   - Where to get: Choose your admin login email address
   - Format: Valid email address (for example admin@yourdomain.com)

10. ADMIN_PASSWORD
   - Status: Required in prod (app refuses to start if missing, under 12 chars, or equal to the old dev default)
   - Where to get: Choose a strong private password
   - Format: String of 12 or more characters

11. CORS_ALLOWED_ORIGINS
   - Status: Required (use a temporary https:// placeholder on first deploy, then update to your live Vercel URL and redeploy)
   - Where to get: Vercel project dashboard URL after deploying frontend
   - Format: Exact HTTPS origin with no trailing slash (for example https://your-app.vercel.app); comma-separated if multiple

12. COOKIE_SECURE
   - Status: Optional in prod (pre-filled; application-prod.yml also enforces Secure and SameSite=None in prod)
   - Where to get: Fixed boolean value
   - Format: true

AI Chatbot and Policy Vector Store (SimpleVectorStore)

13. GEMINI_API_KEY
   - Status: Required for chatbot answers and query embeddings
   - Where to get: Google AI Studio API keys page
   - Format: Gemini API key string

14. GEMINI_CHAT_MODEL
   - Status: Optional (pre-filled with default)
   - Where to get: Supported Google Gemini model ID
   - Format: Model identifier string (default gemini-3.5-flash-lite)

15. GEMINI_EMBEDDING_MODEL
   - Status: Optional (pre-filled with default; must match vector-store.json)
   - Where to get: Supported Google Gemini embedding model ID
   - Format: Model identifier string (default gemini-embedding-001)

16. GEMINI_EMBEDDING_DIMENSIONS
   - Status: Optional (pre-filled with default; must match vector-store.json)
   - Where to get: Native vector dimension count of GEMINI_EMBEDDING_MODEL
   - Format: Integer (default 3072)

17. AI_SIMILARITY_THRESHOLD
   - Status: Optional (pre-filled with default)
   - Where to get: Cosine similarity cutoff for policy RAG retrieval
   - Format: Decimal between 0.0 and 1.0 (default 0.50)

18. POLICIES_DIR
   - Status: Optional (pre-filled with classpath:policies so the Docker image reads the bundled files inside backend/src/main/resources/policies even though ../docs/policies is outside Root Directory backend)
   - Where to get: Pre-filled bundled resource path inside the built application JAR
   - Format: classpath:policies (use ../docs/policies only for local repo-root runs)

Media Uploads (Cloudinary)

19. CLOUDINARY_CLOUD_NAME
   - Status: Required for seller/product image uploads (app still starts without it, upload signing returns config error)
   - Where to get: Cloudinary Dashboard main overview
   - Format: Lowercase cloud name identifier

20. CLOUDINARY_API_KEY
   - Status: Required for image uploads
   - Where to get: Cloudinary Dashboard -> Settings -> Access Keys
   - Format: Numeric API key string

21. CLOUDINARY_API_SECRET
   - Status: Required for signed image uploads
   - Where to get: Cloudinary Dashboard -> Settings -> Access Keys
   - Format: API secret string

Payments (Razorpay)

22. RAZORPAY_KEY_ID
   - Status: Required for checkout payments (app starts without it, checkout returns friendly config error)
   - Where to get: Razorpay Dashboard -> Account & Settings -> API Keys
   - Format: Test or live key ID starting with rzp_test_ or rzp_live_

23. RAZORPAY_KEY_SECRET
   - Status: Required for creating Razorpay orders and verifying payment signatures
   - Where to get: Razorpay Dashboard -> Account & Settings -> API Keys
   - Format: Razorpay key secret string

24. RAZORPAY_WEBHOOK_SECRET
   - Status: Optional (required only if you configure Razorpay webhooks)
   - Where to get: Razorpay Dashboard -> Account & Settings -> Webhooks
   - Format: Secret string configured on your webhook endpoint

Email Notifications (Optional SMTP)

25. MAIL_ENABLED
   - Status: Optional (pre-filled false so prod creates in-app notifications only and never attempts SMTP)
   - Where to get: Fixed boolean toggle
   - Format: false or true

26. MAIL_HOST
   - Status: Optional (only needed when MAIL_ENABLED=true; leave placeholder or omit when false)
   - Where to get: Your SMTP provider (Resend, Brevo, SendGrid, Gmail SMTP)
   - Format: Hostname string (for example smtp.resend.com)

27. MAIL_PORT
   - Status: Optional (only used when MAIL_ENABLED=true)
   - Where to get: Your SMTP provider TLS port
   - Format: Integer port (587 for STARTTLS, 465 for SSL)

28. MAIL_USERNAME
   - Status: Optional (only needed when MAIL_ENABLED=true)
   - Where to get: Your SMTP provider credentials
   - Format: Username string

29. MAIL_PASSWORD
   - Status: Optional (only needed when MAIL_ENABLED=true)
   - Where to get: Your SMTP provider password or API key
   - Format: Password or API token string

30. MAIL_FROM
   - Status: Optional (pre-filled with default)
   - Where to get: Your verified sender address on your SMTP provider
   - Format: Email address (default no-reply@makerly.in)

31. MAIL_SMTP_AUTH
   - Status: Optional (pre-filled true for prod)
   - Where to get: Your SMTP provider settings
   - Format: true or false

32. MAIL_STARTTLS
   - Status: Optional (pre-filled true for prod)
   - Where to get: Your SMTP provider settings
   - Format: true or false

33. MAIL_SMTP_TIMEOUT_MS
   - Status: Optional (pre-filled 5000 for 5-second timeouts)
   - Where to get: Application configuration default
   - Format: Integer milliseconds (5000)

Support Contact

34. SUPPORT_EMAIL
   - Status: Optional (overrides application.yml fallback support email shown in chatbot)
   - Where to get: Your chosen customer support email inbox
   - Format: Valid email address

35. SUPPORT_PHONE
   - Status: Optional (overrides application.yml fallback support phone shown in chatbot)
   - Where to get: Your chosen customer support phone number
   - Format: Phone number string (for example +91-9876543210 or 10 digits)
