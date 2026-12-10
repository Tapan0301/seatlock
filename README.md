<div align="center">

# 🔒 SeatLock

### A high-contention ticket reservation engine that never sells the same seat twice

When 10,000 fans hit "Book" for 500 seats in the same second, SeatLock guarantees **zero oversells**, charges every card **exactly once**, and keeps every downstream system informed, even if Kafka or the payment provider fails mid-booking.

[![CI](https://github.com/Tapan0301/seatlock/actions/workflows/ci.yml/badge.svg)](https://github.com/Tapan0301/seatlock/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-6DB33F?logo=springboot&logoColor=white)
![Spring Cloud Gateway](https://img.shields.io/badge/Spring%20Cloud-Gateway-6DB33F?logo=spring&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.4-4479A1?logo=mysql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-7.4-DC382D?logo=redis&logoColor=white)
![Kafka](https://img.shields.io/badge/Apache%20Kafka-4.0-231F20?logo=apachekafka&logoColor=white)
![React](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)
![Testcontainers](https://img.shields.io/badge/Tested%20with-Testcontainers-2ea44f)

[Screenshots](#-screenshots) · [Architecture](#-architecture) · [How it works](#-how-a-booking-works) · [Run it](#-run-it-locally) · [Skills](#-skills-demonstrated)

</div>

---

## 📸 Screenshots

| Live seat map | Race test: 30 users, 1 seat |
|---|---|
| ![Seat map](docs/screenshots/seat-map.png) | ![Race test](docs/screenshots/race-test.png) |
| **Bookings with hold countdown** | **Kafka-driven notifications** |
| ![My bookings](docs/screenshots/my-bookings.png) | ![Notifications](docs/screenshots/notifications.png) |

<details>
<summary>Admin: create an event</summary>

![Admin](docs/screenshots/admin.png)
</details>

> The **Race test** screen fires N simultaneous hold requests at one seat from N different users. The locking strategy lets exactly one through (`201`) and rejects the rest (`409 SEAT_UNAVAILABLE`), live in the browser.

---

## ✨ Features

| | Feature | How |
|---|---|---|
| 🎯 | **Zero oversell under contention** | Three independent layers: a pluggable locking strategy, JPA `@Version`, and a MySQL `UNIQUE` index on the active seat |
| 🔀 | **3 swappable locking strategies** | Optimistic (`@Version`), Pessimistic (`SELECT … FOR UPDATE`), Redis (`SET NX PX` + Lua compare-and-delete), chosen with one property |
| 🔁 | **Idempotent APIs** | `Idempotency-Key` + request hash + `UNIQUE(user_id, idempotency_key)`. Retries replay the original response, and reusing a key with a different body is rejected |
| 💳 | **Exactly-once payments** | Payment-service dedupes by key `booking-{id}`. A Resilience4j **circuit breaker** wraps the call, and no DB transaction is held open across the network |
| ⏱️ | **Self-healing holds** | A scheduler releases unpaid holds after expiry and settles payments that finished after a timeout (`202 Accepted` path) |
| 📨 | **Transactional outbox → Kafka** | Every booking state change is written to an `outbox_event` row **in the same transaction**, then relayed to the `booking-events` topic: no lost or phantom events |
| 🔔 | **Idempotent consumer** | notification-service dedupes by `UNIQUE(event_uid)`, so at-least-once delivery behaves as exactly-once |
| 🚪 | **API gateway** | Spring Cloud Gateway (WebFlux): single entry point, per-user **Redis token-bucket rate limiting** (`429`), admin-key guard, request-id tracing, internal payment API hidden |
| 🧾 | **RFC 7807 errors** | Consistent `application/problem+json` with machine-readable `code` across all services |
| 🗄️ | **Versioned schema** | Liquibase changelogs with rollbacks, Hibernate in `validate` mode |
| 🖥️ | **React frontend** | Live seat map, hold countdown, pay/cancel, notification feed, and an in-browser concurrency race test |
| ✅ | **CI on every push** | GitHub Actions matrix builds and tests all 4 services in parallel with real MySQL/Redis/Kafka via Testcontainers |

---

## 🏗️ Architecture

```mermaid
flowchart LR
    UI["React UI<br/>:5173"] --> GW
    subgraph Edge
        GW["api-gateway :8080<br/>routing · rate limit · auth headers · request id"]
    end
    GW --> BS["booking-service :8081<br/>holds · locking strategies · saga · outbox"]
    GW --> NS["notification-service :8084<br/>idempotent Kafka consumer"]
    BS -- "idempotent charge<br/>(circuit breaker)" --> PS["payment-service :8082<br/>mock provider · not exposed"]
    BS --> MySQL[("MySQL 8.4<br/>booking_db · payment_db · notification_db")]
    PS --> MySQL
    NS --> MySQL
    BS -- "seat locks" --> Redis[("Redis 7.4")]
    GW -- "token buckets" --> Redis
    BS -- "outbox relay" --> K{{"Kafka<br/>booking-events"}}
    K --> NS
```

| Service | Port | Responsibility |
|---|---|---|
| `api-gateway` | 8080 | The only public door. Routes, rate-limits per user, enforces `X-User-Id` / `X-Admin-Key`, adds `X-Request-Id`, hides `/payments` |
| `booking-service` | 8081 | Events, seat map, holds, confirm/cancel, hold expiry, outbox relay |
| `payment-service` | 8082 | Idempotent charges against a mock provider (internal only) |
| `notification-service` | 8084 | Consumes `booking-events`, stores per-user notifications |
| `frontend` | 5173 | React 19 + Vite UI, proxied to the gateway |

---

## 🔄 How a booking works

```mermaid
sequenceDiagram
    autonumber
    actor U as User
    participant G as api-gateway
    participant B as booking-service
    participant R as Redis / MySQL lock
    participant P as payment-service
    participant K as Kafka
    participant N as notification-service

    U->>G: POST /events/1/holds (Idempotency-Key)
    G->>G: rate limit + X-User-Id check
    G->>B: forward
    B->>R: claim(seat) via active strategy
    alt seat free
        B->>B: TX: seat HELD + booking PENDING + outbox row
        B-->>U: 201 PENDING (expires in 5 min)
    else seat taken
        B-->>U: 409 SEAT_UNAVAILABLE
    end
    U->>G: POST /bookings/{id}/confirm
    G->>B: forward
    B->>P: charge (key = booking-{id}), circuit breaker
    P-->>B: SUCCEEDED + paymentRef
    B->>B: TX: booking CONFIRMED, seat BOOKED, outbox row
    B-->>U: 200 CONFIRMED
    B--)K: outbox relay publishes BOOKING_CONFIRMED
    K--)N: consume (dedupe by event_uid)
    N-->>U: shows in notifications feed
```

### Booking state machine

```mermaid
stateDiagram-v2
    [*] --> PENDING: hold (seat HELD)
    PENDING --> CONFIRMED: payment succeeded (seat BOOKED)
    PENDING --> FAILED: payment declined (seat released)
    PENDING --> RELEASED: user cancels / hold expires
    CONFIRMED --> [*]
    FAILED --> [*]
    RELEASED --> [*]
```

### The three locking strategies

| Strategy | Mechanism | Best when | Loser experience |
|---|---|---|---|
| `optimistic` *(default)* | `@Version` column, `UPDATE … WHERE version = ?` | Collisions are rare | Fails fast at write time |
| `pessimistic` | `SELECT … FOR UPDATE` (PESSIMISTIC_WRITE) | A few very hot rows | Waits in line, no wasted work |
| `redis` | `SET lock:seat:{id} token NX PX` + Lua release | A stampede on few seats | Rejected in Redis before touching MySQL |

Switch with one line: `seatlock.allocation.strategy: redis`. An abstract **oversell test** runs the same scenario against all three: **200 threads race for 10 seats, and exactly 10 holds succeed.**

---

## 🧪 Testing & quality

- **Concurrency tests**: `OptimisticOversellTest`, `PessimisticOversellTest`, `RedisOversellTest` (200 users → 10 seats → exactly 10 winners), against real MySQL and Redis.
- **Integration tests with Testcontainers**: MySQL, Redis and Kafka start in Docker per test run. No mocks for infrastructure.
- **Outbox & consumer tests**: an event written in the booking transaction reaches Kafka, and a duplicate event is stored once.
- **Gateway tests**: routing, `401` without user, `403` without admin key, `404` for hidden payment API, `429` when the token bucket overflows.
- **CI**: GitHub Actions matrix (4 services in parallel), Maven cache, failure reports uploaded as artifacts, nightly scheduled run, Dependabot for actions and dependencies.

---

## 🚀 Run it locally

### Prerequisites
- **Java 25** (Temurin recommended)
- **Docker Desktop** (running)
- **Node.js 20+** (for the UI)
- Git

### 1. Clone and start the infrastructure
```bash
git clone https://github.com/Tapan0301/seatlock.git
cd seatlock
docker compose up -d          # MySQL 8.4, Redis 7.4, Kafka 4.0 (KRaft)
```

### 2. Start the four services (one terminal each)
```bash
cd services/payment-service       && ./mvnw spring-boot:run   # :8082
cd services/booking-service       && ./mvnw spring-boot:run   # :8081
cd services/notification-service  && ./mvnw spring-boot:run   # :8084
cd services/api-gateway           && ./mvnw spring-boot:run   # :8080
```
> On Windows PowerShell use `.\mvnw.cmd spring-boot:run`.

### 3. Start the frontend
```bash
cd frontend
npm install
npm run dev
```
Open **http://localhost:5173** → **Admin** → *Create event* → hold a seat → *Pay & confirm* → watch **Notifications** → try the **Race test**.

### 4. Or use the API directly (through the gateway)
```bash
# create an event (admin)
curl -X POST localhost:8080/api/v1/admin/events \
  -H "X-Admin-Key: local-dev-admin-key" -H "Content-Type: application/json" \
  -d '{"name":"Demo","venue":"Arena","startsAt":"2027-06-01T18:00:00Z","section":"A","rows":2,"seatsPerRow":5,"price":100.00}'

# seat map
curl localhost:8080/api/v1/events/1/seats -H "X-User-Id: alice"

# hold a seat (idempotent)
curl -X POST localhost:8080/api/v1/events/1/holds \
  -H "X-User-Id: alice" -H "Idempotency-Key: k1" -H "Content-Type: application/json" -d '{"seatId":1}'

# confirm and pay
curl -X POST localhost:8080/api/v1/bookings/1/confirm -H "X-User-Id: alice"

# notifications (from Kafka)
curl localhost:8080/api/v1/notifications -H "X-User-Id: alice"
```

### 5. Run the tests
```bash
cd services/booking-service && ./mvnw verify     # needs Docker for Testcontainers
```

### API reference

| Method | Path | Headers | Result |
|---|---|---|---|
| `POST` | `/api/v1/admin/events` | `X-Admin-Key` | `201` event with generated seats |
| `GET` | `/api/v1/events/{id}/seats` | `X-User-Id` | seat map |
| `POST` | `/api/v1/events/{id}/holds` | `X-User-Id`, `Idempotency-Key` | `201` PENDING · `409` taken · `422` key reused |
| `GET` | `/api/v1/bookings/{id}` | `X-User-Id` | booking |
| `POST` | `/api/v1/bookings/{id}/confirm` | `X-User-Id` | `200` CONFIRMED · `202` payment pending · `410` hold expired |
| `DELETE` | `/api/v1/bookings/{id}` | `X-User-Id` | `200` RELEASED |
| `GET` | `/api/v1/notifications` | `X-User-Id` | latest notifications |

---

## 📁 Project structure

```
seatlock/
├── .github/
│   ├── workflows/ci.yml           # matrix CI for all services
│   └── dependabot.yml
├── services/
│   ├── api-gateway/               # Spring Cloud Gateway (WebFlux), rate limiting, filters
│   ├── booking-service/           # core domain: strategies, holds, saga, outbox
│   │   └── src/main/java/com/seatlock/booking/
│   │       ├── strategy/          # Optimistic / Pessimistic / Redis locking
│   │       ├── service/           # HoldService, BookingService, OutboxService
│   │       ├── client/            # PaymentClient (circuit breaker)
│   │       └── scheduler/         # HoldExpiryScheduler, OutboxRelay → Kafka
│   ├── payment-service/           # idempotent payments, mock provider
│   └── notification-service/      # Kafka consumer, idempotent by event id
├── frontend/                      # React 19 + Vite UI
├── infra/mysql/init/              # creates the three databases
├── docs/                          # ADRs, architecture, screenshots
└── docker-compose.yml             # MySQL, Redis, Kafka
```

---

## 🧠 Skills demonstrated

| Skill | Where it shows up in SeatLock |
|---|---|
| **Concurrency control** | Built and benchmarked three strategies for the same `claim(seatId)` contract (optimistic versioning, row-level `FOR UPDATE`, Redis distributed lock with an owner token and atomic Lua release). Found and fixed a real race where a transaction's MySQL snapshot predated the Redis lock. |
| **Distributed systems design** | Defense in depth against oversell (strategy + `@Version` + unique index), idempotency keys end-to-end, saga-style confirm with compensation, timeouts and hold expiry, `202` for in-doubt payments. |
| **Event-driven architecture** | Transactional outbox pattern to avoid dual-write inconsistency, Kafka relay with at-least-once delivery, idempotent consumer for effectively-once processing. |
| **Resilience engineering** | Resilience4j circuit breaker on payments, no DB transaction held across network calls, background reconciliation of stuck holds, graceful `202 Accepted` path. |
| **Java & Spring ecosystem** | Java 25, Spring Boot 4, Spring Data JPA / Hibernate 7, Spring Kafka, Spring Data Redis, Spring Cloud Gateway (reactive WebFlux), `@ConfigurationProperties` records with validation. |
| **API design** | RESTful resources, RFC 7807 problem details with stable error codes, correct status semantics (`201/202/409/410/422/429`), idempotent `POST`. |
| **Microservices & API gateway** | Four independently deployable services, database-per-service, gateway with per-user Redis token-bucket rate limiting, request-id propagation, internal APIs hidden from the edge. |
| **Data modelling & migrations** | MySQL schema with generated columns and partial-uniqueness tricks (`UNIQUE(active_seat_id)`), Liquibase changesets with rollbacks, Hibernate `validate` mode. |
| **Testing** | Multi-threaded oversell tests with a starting-gun latch, Testcontainers for MySQL/Redis/Kafka, embedded fake HTTP server for gateway tests, test-per-strategy via an abstract base class. |
| **DevOps & CI/CD** | Docker Compose environment (KRaft Kafka, health checks, init scripts), GitHub Actions matrix pipeline with caching, artifacts, scheduled runs, Dependabot, diagnosing flaky CI from logs. |
| **Frontend** | React 19 + Vite SPA with live polling, optimistic UX, countdown timers, toasts, and an in-browser concurrency test harness. Dev proxy keeps the browser behind the gateway. |

---

## 🗺️ Roadmap

- [x] payment-service: idempotent charges, mock provider
- [x] booking-service: 3 locking strategies, holds, confirm saga, expiry sweep
- [x] Transactional outbox + Kafka + notification-service
- [x] API gateway with rate limiting
- [x] React frontend
- [x] GitHub Actions CI
- [ ] Refund compensation for late-successful payments
- [ ] Redis seat-map cache with invalidation
- [ ] Dockerfiles + one-command `docker compose up` for the whole stack
- [ ] Prometheus + Grafana dashboards, OpenTelemetry tracing
- [ ] k6 load test: 10,000 users / 500 seats, per-strategy p50/p95/p99
- [ ] Helm charts on kind with queue-depth autoscaling

---

## 👤 Author

**Rishi**: Backend Software Engineer · Java · Spring Boot · Distributed Systems
AWS Certified Solutions Architect · AWS Certified Data Engineer · Databricks Certified Data Engineer Professional

⭐ If this project helped you think about concurrency differently, consider starring it.
