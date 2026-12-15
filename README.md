# ✈️ SkyHop — Travel Search & Booking Engine

![CI](https://github.com/Bhavna-GK/travel-booking-engine/actions/workflows/ci.yml/badge.svg)

A flight search and seat booking system that shows how to solve two classic booking problems:

1. **Never double-book a seat**: if 10 people click the same seat at the same moment, exactly one gets it.
2. **Never charge twice**: if a user double-clicks "Confirm" or the network retries, they still get exactly one booking.

**Stack:** Java 17 · Spring Boot 3 · PostgreSQL · Redis · Flyway · React · Tailwind · Docker · GitHub Actions

---

## Architecture

```mermaid
flowchart LR
    U[User / Browser] --> FE[React SPA<br/>served by nginx]
    FE -- /api --> BE[Spring Boot API]
    BE -- search results cache, 5 min TTL --> R[(Redis)]
    BE -- flights, seats, bookings<br/>SELECT ... FOR UPDATE --> DB[(PostgreSQL)]
```

| Request | What happens |
|---|---|
| `GET /api/flights/search?from=BLR&to=DEL&date=2026-12-20` | Served from **Redis** if cached; otherwise queried from Postgres and cached for 5 minutes |
| `GET /api/flights/{id}/seats` | Live seat map from Postgres (never cached) |
| `POST /api/bookings` + `Idempotency-Key` header | Locks the seat row, books it once, evicts the search cache |
| `GET /api/bookings/{ref}` | Look up a booking |

## How double booking is prevented

```mermaid
sequenceDiagram
    participant A as Request A
    participant B as Request B
    participant DB as PostgreSQL
    A->>DB: SELECT seat 1A FOR UPDATE
    B->>DB: SELECT seat 1A FOR UPDATE (waits)
    A->>DB: seat = BOOKED, insert booking, COMMIT
    DB-->>B: lock released, sees BOOKED
    B-->>B: 409 Conflict "Seat no longer available"
```

- **Pessimistic row lock** (`SELECT ... FOR UPDATE`) on the seat makes concurrent requests for the same seat queue up in the database.
- **Idempotency key**: the client sends a UUID per booking attempt. A retry with the same key returns the original booking (`200` + `Idempotent-Replayed: true`) instead of creating a new one. The key is re-checked *after* taking the lock, so even two simultaneous retries are safe. A `UNIQUE` constraint on the key is the final backstop.
- **Reusing a key for a different seat** returns `422`.

This is proven by [`BookingConcurrencyTest`](backend/src/test/java/dev/bhavanagk/travel/booking/BookingConcurrencyTest.java), which fires 10 parallel bookings at the same seat against a real PostgreSQL (Testcontainers) and asserts exactly one succeeds.

Design decisions are recorded in [`docs/adr`](docs/adr).

## Run it locally

Requires only **Docker Desktop**.

```bash
docker compose up --build
```

| What | URL |
|---|---|
| App | http://localhost:3000 |
| API docs (Swagger) | http://localhost:8080/swagger-ui.html |
| Health | http://localhost:8080/actuator/health |

Demo flights are generated automatically for the next 31 days between Bengaluru, Delhi, Mumbai, Chennai, Hyderabad and Kolkata.

### Try the idempotency behaviour yourself

```bash
# First call: 201 Created
curl -i -X POST http://localhost:8080/api/bookings \
  -H "Content-Type: application/json" -H "Idempotency-Key: demo-123" \
  -d '{"flightId":1,"seatNumber":"3C","passengerName":"Asha","email":"asha@example.com"}'

# Same call again: 200 OK, same booking reference, header Idempotent-Replayed: true
```

## Project structure

```
backend/   Spring Boot API (flight, booking, config, common packages), Flyway migrations, tests
frontend/  React + Vite + Tailwind UI, nginx config
docs/adr/  Architecture Decision Records
```

## What I'd do at scale

- Add a short **seat hold** (e.g. 10 minutes, `HELD` status with expiry) so the payment step can't be beaten by another user.
- Move search to a **read replica** or a search index; keep booking writes on the primary.
- Shard seat inventory by flight, and use **optimistic locking** for low-contention flights to reduce lock waits.
- Publish `BookingConfirmed` events (Kafka / outbox pattern) for email, loyalty and analytics.
- Put rate limiting and an API gateway in front of the booking endpoint.

---

Built by [Bhavana GK](https://bhavanagk.dev)
