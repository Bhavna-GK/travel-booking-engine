package dev.bhavanagk.travel.common;

public class IdempotencyConflictException extends RuntimeException {
    public IdempotencyConflictException() {
        super("This Idempotency-Key was already used for a different booking request");
    }
}
