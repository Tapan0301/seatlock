# SeatLock frontend

React 19 + Vite. Talks only to the api-gateway (`http://localhost:8080`) through Vite's dev proxy.

## Run

```powershell
# 1. backend: docker compose up -d, then start payment (8082), booking (8081), notification (8084), api-gateway (8080)
# 2. frontend
cd frontend
npm install
npm run dev
```

Open http://localhost:5173

## Screens

| Tab | What it calls |
|---|---|
| Admin | `POST /api/v1/admin/events` (X-Admin-Key) |
| Seat map | `GET /api/v1/events/{id}/seats`, `POST /api/v1/events/{id}/holds` (Idempotency-Key) |
| My bookings | `GET/POST confirm/DELETE /api/v1/bookings/{id}` |
| Notifications | `GET /api/v1/notifications` (filled from Kafka by notification-service) |
| Race test | N concurrent holds for one seat; exactly one 201, the rest 409 |

Change "Signed in as" at the top to act as a different user (it sets the `X-User-Id` header).
