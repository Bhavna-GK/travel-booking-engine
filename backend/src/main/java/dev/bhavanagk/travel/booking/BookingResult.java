package dev.bhavanagk.travel.booking;

/** @param replayed true when the same Idempotency-Key was seen before and the original booking is returned */
public record BookingResult(BookingResponse booking, boolean replayed) {
}
