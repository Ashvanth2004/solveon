# SOLVEON

> **Any Domain. Any Problem. Solved Together with AI & Human Minds.**

Solveon is a full-stack, multi-domain, AI-powered real-time problem-solving platform built with **Java 21**, **Spring Boot 3**, **PostgreSQL (`pgvector`)**, **Ollama Local AI**, **WebSocket/STOMP**, **React 18**, **TypeScript**, and **Tailwind CSS** — using 100% free and open-source technologies.

---

## Architecture & Technology Compatibility

| Layer | Technology | Version | Rationale |
| :--- | :--- | :--- | :--- |
| **Frontend** | React + Vite + TypeScript | React 18.3 / Vite 5.4 / TS 5.6 | Fast builds, strict typing, broad ecosystem stability |
| **UI & Forms** | Tailwind CSS, Lucide Icons, React Hook Form, Zod | Tailwind 3.4 / Zod 3.23 | Custom dark-navy/glass design system with schema validation |
| **Real-Time Client** | `@stomp/stompjs` + `sockjs-client` | STOMP 7.0 / SockJS 1.6 | Reliable WebSocket messaging with SockJS fallback |
| **Backend** | Java 21 + Spring Boot 3.2.5 | JDK 21 / Spring Security 6.2 | Virtual-thread-ready LTS JVM, stateless JWT, RBAC |
| **Auth & Security** | JJWT + BCrypt | JJWT 0.12.6 / BCrypt(12) | Industry-standard HS256 JWT + salted password hashing |
| **Database** | PostgreSQL + Hibernate + Flyway | PostgreSQL 16+ / Flyway 10.10 | Versioned SQL migrations, normalized schema, N+1 prevention |

---

## Project Structure

```
solveon/
├── backend/                  # Spring Boot 3 REST + WebSocket API
│   ├── src/main/java/com/solveon/
│   │   ├── config/           # Security, CORS, WebSocket, Upload, DataSeeder
│   │   ├── controller/       # REST & STOMP controllers
│   │   ├── dto/              # Request/Response records & ApiResponse wrapper
│   │   ├── entity/           # 13 JPA entities (User, Problem, Solution, etc.)
│   │   ├── exception/        # Centralized GlobalExceptionHandler
│   │   ├── mapper/           # DtoMapper
│   │   ├── repository/       # Spring Data JPA repositories with @EntityGraph
│   │   ├── security/         # JWT filter, UserPrincipal, RateLimitFilter
│   │   ├── service/          # Transactional business logic & reputation ledger
│   │   └── websocket/        # STOMP JWT ChannelInterceptor & RoomPresenceTracker
│   └── src/main/resources/
│       └── db/migration/     # Flyway PostgreSQL migrations (V1, V2)
├── frontend/                 # React + Vite + TypeScript SPA
│   └── src/
│       ├── api/              # Axios client + typed API service modules
│       ├── components/       # Reusable UI kit, ProblemCard, AppLayout
│       ├── contexts/         # AuthContext, ThemeContext, ToastContext
│       ├── pages/            # All 17 application pages
│       └── test/             # Vitest + React Testing Library specs
├── database/                 # PostgreSQL initialization script (init.sql)
├── docs/                     # REST API, WebSocket, and Deployment docs
├── docker-compose.yml        # PostgreSQL + Backend + Frontend orchestration
└── .env.example              # Environment variable template
```

---

## Quick Start (Local Development)

### 1. Start the Backend
```bash
cd backend
mvn spring-boot:run
```
- Runs on `http://localhost:8080`.
- Default `dev` profile uses Flyway migrations on a local PostgreSQL-compatible store (`./data/solveon_dev`) so it works immediately with zero manual DB setup.
- To run against **PostgreSQL**, execute `database/init.sql` first and run with `-Dspring-boot.run.profiles=prod`.

### 2. Start the Frontend
```bash
cd frontend
npm install
npm run dev
```
- Runs on `http://localhost:5173` (proxies `/api`, `/ws`, and `/uploads` to `localhost:8080`).

### Sample Development Accounts (Seeded Automatically)
| Role | Username | Password |
| :--- | :--- | :--- |
| Member | `alex_dev` | `Solveon123!` |
| Member | `priya_sys` | `Solveon123!` |
| Member | `marcus_ui` | `Solveon123!` |
| Admin | `admin` | `Admin123!` |

---

## Running Tests

### Backend Tests (JUnit 5 + Mockito + MockMvc Integration)
```bash
cd backend
mvn test
```

### Frontend Tests (Vitest + React Testing Library)
```bash
cd frontend
npm test
```

---

## Documentation
- [REST API Reference](docs/REST_API.md)
- [WebSocket & STOMP Protocol](docs/WEBSOCKET_API.md)
- [Local & Free-Tier Deployment Guide](docs/DEPLOYMENT.md)
