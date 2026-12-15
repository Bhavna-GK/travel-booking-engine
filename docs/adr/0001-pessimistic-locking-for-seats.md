# ADR 0001: Pessimistic row locking to prevent double booking

**Status:** Accepted

## Context
Popular seats get requested by many users at the same moment. Two requests that both read the seat as `AVAILABLE` and then both write `BOOKED` would double-book it.

## Options considered
1. **Optimistic locking** (`@Version` column): no waiting, but under contention most requests fail with a retryable error and need client retries.
2. **Pessimistic locking** (`SELECT ... FOR UPDATE`): concurrent requests for the *same seat* wait briefly; requests for different seats are not affected.
3. **Distributed lock in Redis**: adds a second source of truth and failure modes (lock expiry while the DB transaction is still running).

## Decision
Use a pessimistic write lock on the single seat row inside the booking transaction. The lock is held for a few milliseconds and scoped to one row, so contention is limited to people fighting over the same seat, which is exactly the case where we want them serialised.

## Consequences
- Correctness is guaranteed by PostgreSQL, and is proven by a Testcontainers test with 10 parallel requests.
- For very high contention, optimistic locking or a seat-hold step would reduce lock waits (see README, "What I'd do at scale").
