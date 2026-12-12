# Solveon Local Execution & Zero-Investment Free Deployment Guide

## 1. Zero-Investment Local Setup (Recommended)

Everything runs locally with **zero paid subscriptions or API keys**:
- **Frontend**: React 18 + Vite + Tailwind CSS
- **Backend**: Java 21 + Spring Boot 3.2.5 + Spring WebSocket/STOMP
- **Local AI & Embeddings**: Ollama (`llama3.2` + `nomic-embed-text` at `http://localhost:11434`) with automatic zero-config `LocalDomainIntelligenceEngine` fallback when Ollama is offline
- **Database**: PostgreSQL 16 (`pgvector/pgvector:pg16`, with optional `database/pgvector_migration.sql`) or automatic file-backed H2 in PostgreSQL compatibility mode under the `dev` profile

### Option A: Local PostgreSQL (`prod` profile)
1. Start PostgreSQL and run `database/init.sql` as superuser (`psql -U postgres -f database/init.sql`).
2. Copy `.env.example` to `.env` and set `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`.
3. Run the backend with PostgreSQL:
   ```bash
   cd backend
   mvn spring-boot:run -Dspring-boot.run.profiles=prod
   ```
   Flyway automatically executes `V1__init_schema.sql` and `V2__seed_defaults.sql`.

### Option B: Zero-Config Dev Mode (`dev` profile)
If you want to launch immediately without setting up local PostgreSQL credentials:
```bash
cd backend
mvn spring-boot:run
```
The default `dev` profile runs Flyway migrations against a local file-backed database (`./data/solveon_dev`) in `MODE=PostgreSQL`.

### Option C: Docker Compose (Full Stack)
```bash
docker compose up --build
```
- Frontend: `http://localhost:5173`
- Backend API: `http://localhost:8080/api/health`
- PostgreSQL: `localhost:5432`

---

## 2. Optional Free-Tier Cloud Deployment (No Mandatory Payment)

| Layer | Free-Tier Option | Typical Limits | Alternative |
| :--- | :--- | :--- | :--- |
| **PostgreSQL** | **Neon** or **Supabase** Free Tier | 500 MB storage, auto-pause after inactivity | Self-hosted PostgreSQL / Docker Compose |
| **Spring Boot Backend** | **Render** Free Web Service or **Koyeb** Free Nano | 512 MB RAM, sleeps after 15 min idle (cold start ~30s) | Local JAR / Oracle Cloud Always Free VM |
| **React Frontend** | **Vercel** Hobby or **Cloudflare Pages** | 100 GB bandwidth / month (non-commercial) | Nginx container in `docker-compose.yml` |

### Production Environment Variables Checklist
Set these variables on your host (never commit `.env`):
- `SPRING_PROFILES_ACTIVE=prod`
- `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`
- `JWT_SECRET` (random 32+ character cryptographic secret)
- `CORS_ALLOWED_ORIGINS` (your deployed frontend HTTPS origin)
- `VITE_API_URL` (`https://<your-backend-domain>/api`)
- `VITE_WS_URL` (`https://<your-backend-domain>/ws`)
