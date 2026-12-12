# Solveon Real-Time WebSocket & STOMP Guide

Solveon uses **Spring WebSocket + STOMP** with **SockJS** fallback (`/ws`) and a native WebSocket endpoint (`/ws-native`).

---

## 1. Connection & JWT Authentication

On STOMP `CONNECT`, clients must pass the JWT access token in the STOMP native header:

```
Authorization: Bearer <jwt_token>
```

`StompAuthChannelInterceptor` intercepts `CONNECT`, validates the JWT signature and expiration via `JwtService`, verifies the user account is active and not suspended, and binds the `UserPrincipal` to the WebSocket session. Unauthenticated `CONNECT`, `SUBSCRIBE`, or `SEND` frames are rejected.

---

## 2. Topics & Destinations

### Client -> Server (`@MessageMapping` under `/app`)
| Destination | Payload | Behavior |
| :--- | :--- | :--- |
| `/app/problems/{problemId}/join` | `{}` | Registers session in `RoomPresenceTracker`, broadcasts presence list & `JOIN` banner |
| `/app/problems/{problemId}/leave` | `{}` | Removes session from room, broadcasts presence list & `LEAVE` banner |
| `/app/problems/{problemId}/chat` | `{ "content": "..." }` | Persists `Message` in PostgreSQL, broadcasts to `/topic/problems/{problemId}`, notifies problem owner; if content contains `@solveon`, triggers `AiCopilotService.respondInRoom(...)` (`MessageType.AI_RESPONSE`) |
| `/app/problems/{problemId}/typing` | `{ "typing": true \| false }` | Broadcasts typing status to `/topic/problems/{problemId}/typing` |

### Server -> Client Subscriptions
| Topic / Queue | Payload | Description |
| :--- | :--- | :--- |
| `/topic/problems/{problemId}` | `ChatMessageDto` | Real-time chat messages + join/leave events |
| `/topic/problems/{problemId}/presence` | `PresenceEventDto` | Live online participants list (`onlineUsers`) |
| `/topic/problems/{problemId}/typing` | `TypingEventDto` | Live typing indicators |
| `/topic/problems/{problemId}/updates` | `{ type, payload }` | Live updates when solutions are added, voted, or accepted (`PROBLEM_SOLVED`) |
| `/user/queue/notifications` | `NotificationDto` | Real-time user-targeted notifications (new solution, upvote, acceptance, comment) |

---

## 3. Scaling to Multiple Backend Instances (Redis Pub/Sub Extension)

In single-instance local mode, `enableSimpleBroker("/topic", "/queue")` holds subscriptions and `RoomPresenceTracker` keeps room presence in local JVM memory (`ConcurrentHashMap`).

To scale horizontally across multiple Spring Boot replicas:
1. Replace `enableSimpleBroker` with either:
   - **External STOMP Broker Relay** (`enableStompBrokerRelay` backed by RabbitMQ/ActiveMQ STOMP), **or**
   - **Redis Pub/Sub Relay**: add `spring-boot-starter-data-redis`, publish `ChatMessageDto`, `PresenceEventDto`, and `NotificationDto` events to Redis channels (`solveon:room:{problemId}`, `solveon:user:{username}`), and subscribe via `RedisMessageListenerContainer` on every node to forward frames through `SimpMessagingTemplate`.
2. Move `RoomPresenceTracker` state from `ConcurrentHashMap` into **Redis Sets / Hashes** (`SET problem:{id}:online:{sessionId}` with TTL heartbeats) so presence stays consistent across nodes.
