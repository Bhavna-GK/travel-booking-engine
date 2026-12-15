package dev.bhavanagk.travel.booking;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.Optional;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.bhavanagk.travel.common.IdempotencyConflictException;
import dev.bhavanagk.travel.common.NotFoundException;
import dev.bhavanagk.travel.config.CacheConfig;
import dev.bhavanagk.travel.flight.Seat;
import dev.bhavanagk.travel.flight.SeatRepository;

/**
 * Books a seat exactly once.
 *
 * <ul>
 *   <li><b>Idempotency:</b> the client sends an Idempotency-Key per booking attempt. Retrying with the same key
 *       (double click, network retry) returns the original booking instead of charging twice.</li>
 *   <li><b>No double booking:</b> the seat row is locked with SELECT ... FOR UPDATE, so concurrent requests for the
 *       same seat are serialised by the database. Only the first one finds it AVAILABLE.</li>
 * </ul>
 */
@Service
public class BookingService {

    private static final String REF_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final BookingRepository bookingRepository;
    private final SeatRepository seatRepository;

    public BookingService(BookingRepository bookingRepository, SeatRepository seatRepository) {
        this.bookingRepository = bookingRepository;
        this.seatRepository = seatRepository;
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.FLIGHT_SEARCH, allEntries = true)
    public BookingResult book(String idempotencyKey, BookingRequest request) {
        validateKey(idempotencyKey);

        // 1. Fast path: this exact request was already processed.
        Optional<BookingResult> replay = findReplay(idempotencyKey, request);
        if (replay.isPresent()) {
            return replay.get();
        }

        // 2. Lock the seat row. Concurrent requests for this seat wait here.
        String seatNumber = request.seatNumber().toUpperCase(Locale.ROOT);
        Seat seat = seatRepository.findForUpdate(request.flightId(), seatNumber)
                .orElseThrow(() -> new NotFoundException(
                        "Seat " + seatNumber + " not found on flight " + request.flightId()));

        // 3. Re-check after acquiring the lock: a concurrent request with the same key may have just committed.
        replay = findReplay(idempotencyKey, request);
        if (replay.isPresent()) {
            return replay.get();
        }

        // 4. Book it. Throws SeatUnavailableException (409) if someone else got there first.
        seat.book();
        Booking booking = bookingRepository.save(new Booking(
                newBookingRef(), idempotencyKey, seat.getFlight(), seat,
                request.passengerName().trim(), request.email().trim(), seat.getFlight().getPrice()));
        return new BookingResult(BookingResponse.from(booking), false);
    }

    @Transactional(readOnly = true)
    public BookingResponse get(String bookingRef) {
        return bookingRepository.findByBookingRef(bookingRef.toUpperCase(Locale.ROOT))
                .map(BookingResponse::from)
                .orElseThrow(() -> new NotFoundException("Booking " + bookingRef + " not found"));
    }

    private Optional<BookingResult> findReplay(String idempotencyKey, BookingRequest request) {
        return bookingRepository.findByIdempotencyKey(idempotencyKey).map(existing -> {
            if (!existing.matches(request)) {
                throw new IdempotencyConflictException();
            }
            return new BookingResult(BookingResponse.from(existing), true);
        });
    }

    private static void validateKey(String key) {
        if (key == null || key.isBlank() || key.length() > 64) {
            throw new IllegalArgumentException("Idempotency-Key header is required (max 64 characters)");
        }
    }

    private static String newBookingRef() {
        StringBuilder sb = new StringBuilder("TB");
        for (int i = 0; i < 6; i++) {
            sb.append(REF_CHARS.charAt(RANDOM.nextInt(REF_CHARS.length())));
        }
        return sb.toString();
    }
}
