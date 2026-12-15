# ADR 0003: Cache flight search results in Redis

**Status:** Accepted

## Context
Search is read-heavy (many searches per booking) and the result for a route and date changes slowly.

## Decision
Cache search results in Redis per `origin:destination:date` with a 5-minute TTL. Evict the search cache whenever a booking succeeds. The seat map and the booking itself always read live from PostgreSQL.

## Consequences
- Fast repeated searches and less database load.
- "Seats left" in search results can be briefly stale; this is acceptable because the booking step re-checks the seat under a lock.
