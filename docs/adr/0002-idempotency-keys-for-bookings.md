# ADR 0002: Idempotency keys on the booking endpoint

**Status:** Accepted

## Context
Users double-click, mobile networks retry, and load balancers time out. A non-idempotent `POST /bookings` can create two bookings and two charges for one intent.

## Decision
- The client generates a UUID per booking attempt and sends it in an `Idempotency-Key` header.
- The key is stored in a `UNIQUE` column on the booking.
- If the key already exists, the original booking is returned with `200 OK` and `Idempotent-Replayed: true`.
- The key is checked before **and after** acquiring the seat lock, so two simultaneous retries also resolve to one booking.
- If a key is reused with a *different* flight or seat, the API returns `422` rather than silently returning an unrelated booking.

## Consequences
- Safe retries for clients with no extra infrastructure.
- Keys are kept forever in this demo; a production system would expire them after e.g. 24 hours.
