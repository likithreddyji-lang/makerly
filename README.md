# Makerly

Marketplace where independent makers across India sell handmade and innovative products directly to buyers.

## Local Infrastructure Setup (MySQL 8 + Qdrant)

1. Copy `.env.example` to `.env` and adjust any secrets or ports as needed:
   ```bash
   cp .env.example .env
   ```
   > Note: `docker-compose.yml` maps MySQL to host port `3307` by default (`MYSQL_PORT=3307`) so it does not collide with a local MySQL installation on `3306`. Set `MYSQL_PORT=3306` and update `DB_URL` in `.env` if you prefer `3306`.

2. Start MySQL 8 and Qdrant:
   ```bash
   docker compose up -d
   ```

3. Verify both services are running:
   ```bash
   docker compose ps
   ```
   - MySQL 8: `localhost:3307` (database: `makerly`)
   - Qdrant REST API / Dashboard: `http://localhost:6333/dashboard`
   - Qdrant gRPC (used by Spring AI): `localhost:6334`

4. Stop services when done:
   ```bash
   docker compose down
   ```

## Documentation

- [Project Brief](docs/PROJECT_BRIEF.md)
- [Progress Log](docs/PROGRESS.md)
- [Backend README](backend/README.md) (available after Stage 10)
