# Solveon REST API Reference

Base URL: `http://localhost:8080/api`

All endpoints return a consistent `ApiResponse<T>` envelope:
```json
{
  "success": true,
  "message": "Success",
  "data": { ... },
  "errors": null,
  "timestamp": "2026-12-08T13:00:00Z"
}
```

Authenticated requests must include:
```
Authorization: Bearer <jwt_token>
```

---

## Health & Authentication
| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/health` | Public | Health check |
| `POST` | `/api/auth/register` | Public (Rate-limited) | Register account (BCrypt password hash + JWT response) |
| `POST` | `/api/auth/login` | Public (Rate-limited) | Authenticate by username or email |
| `GET` | `/api/auth/me` | Required | Get authenticated user's profile & stats |
| `POST` | `/api/auth/logout` | Required | Stateless logout acknowledgement |

## Dashboard & Leaderboard
| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/dashboard?domain=all\|tech\|...` | Optional | Multi-domain counts, AI-assisted vs human-solved KPIs, trending, recent, skill-recommended problems |
| `GET` | `/api/leaderboard?period=all-time\|weekly&domain=...&limit=20` | Public | All-time or 7-day reputation leaderboard, filterable by domain |

## Problems, Domains, Semantic Search & Attachments
| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/problems` | Public | Search & filter (`q`, `domain`, `language`, `categoryId`, `tag`, `difficulty`, `status`, `sort`, `page`, `size`) |
| `GET` | `/api/problems/similar?q=...&domain=...` | Public | Semantic vector similarity search across problems |
| `GET` | `/api/problems/my` | Required | Problems created by current user |
| `GET` | `/api/problems/{id}` | Public | Full problem details with adaptive context (`CODE`, `FORMULA`, `DATA_TABLE`, `SCENARIO`) & AI triage |
| `POST` | `/api/problems` | Required | Publish multi-domain problem (triggers semantic indexing & optional AI auto-triage) |
| `POST` | `/api/problems/{id}/ai-triage` | Required | Run Solveon AI Co-Pilot triage & draft solution on demand |
| `PUT` | `/api/problems/{id}` | Owner / Admin | Update problem fields or status |
| `DELETE` | `/api/problems/{id}` | Owner / Admin | Delete problem |
| `GET` | `/api/domains` | Public | Multi-domain list with problem counts |
| `GET` | `/api/categories` | Public | Categories with problem counts |
| `GET` | `/api/tags` | Public | Available tags |
| `POST` | `/api/attachments/upload` | Required | Upload screenshot (`png`, `jpg`, `jpeg`, `gif`, `webp`, max 5 MB) |

## Solutions, Comments & Votes
| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/problems/{problemId}/solutions` | Optional | List solutions sorted by accepted, upvotes, createdAt |
| `GET` | `/api/solutions/my` | Required | Solutions submitted by current user |
| `POST` | `/api/problems/{problemId}/solutions` | Required | Submit solution (notifies problem author + broadcasts STOMP update) |
| `PUT` | `/api/solutions/{solutionId}` | Owner | Edit solution |
| `DELETE` | `/api/solutions/{solutionId}` | Owner / Admin | Delete solution |
| `POST` | `/api/solutions/{solutionId}/vote` | Required | Toggle upvote (+2 / -2 rep to solution author; self-vote rejected) |
| `POST` | `/api/solutions/{solutionId}/verify` | Required | Expert-verify an `AI_AGENT` solution draft (+10 rep) |
| `POST` | `/api/solutions/{solutionId}/accept` | Problem Owner Only | Accept best solution, set problem `SOLVED`, award +20 solver & +5 owner rep |
| `GET` | `/api/problems/{problemId}/comments` | Public | List problem clarification comments |
| `POST` | `/api/problems/{problemId}/comments` | Required | Comment on problem |
| `POST` | `/api/solutions/{solutionId}/comments` | Required | Comment on solution |

## Discussion History, Notifications & Users
| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/problems/{problemId}/messages` | Required | Persisted discussion room message history (last 100) |
| `POST` | `/api/problems/{problemId}/messages` | Required | Send & persist chat message (also broadcast over STOMP) |
| `GET` | `/api/problems/{problemId}/presence` | Public | Currently online participants in room |
| `GET` | `/api/notifications` | Required | Paginated user notifications |
| `GET` | `/api/notifications/unread-count` | Required | Unread count `{ "count": N }` |
| `PATCH` | `/api/notifications/{id}/read` | Required | Mark notification as read |
| `PATCH` | `/api/notifications/read-all` | Required | Mark all notifications as read |
| `GET` | `/api/users/profile/{username}` | Optional | Public profile + reputation ledger |
| `PUT` | `/api/users/me/profile` | Required | Update name, bio, avatar, skills |
| `PUT` | `/api/users/me/settings` | Required | Update theme & notification settings |
| `PUT` | `/api/users/me/password` | Required | Change password (verifies current BCrypt hash) |

## Moderation & Admin (`ROLE_ADMIN`)
| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/reports` | Required | Submit content/user abuse report |
| `GET` | `/api/admin/stats` | Admin | Platform user, problem, solution, and report stats |
| `GET` | `/api/admin/users` | Admin | Paginated user directory search |
| `PATCH` | `/api/admin/users/{userId}/suspend` | Admin | Suspend or restore user account |
| `GET` | `/api/admin/reports` | Admin | List moderation reports |
| `PATCH` | `/api/admin/reports/{reportId}` | Admin | Resolve or dismiss report |
| `DELETE` | `/api/admin/problems/{problemId}` | Admin | Remove inappropriate problem |
