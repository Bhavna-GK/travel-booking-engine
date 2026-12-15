package dev.bhavanagk.travel.booking;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    /**
     * 201 Created for a new booking, 200 OK with header Idempotent-Replayed: true for a retry,
     * 409 Conflict if the seat is taken, 422 if the key was used for a different request.
     */
    @PostMapping
    public ResponseEntity<BookingResponse> create(@RequestHeader("Idempotency-Key") String idempotencyKey,
                                                  @Valid @RequestBody BookingRequest request) {
        BookingResult result = bookingService.book(idempotencyKey, request);
        if (result.replayed()) {
            return ResponseEntity.ok().header("Idempotent-Replayed", "true").body(result.booking());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(result.booking());
    }

    @GetMapping("/{bookingRef}")
    public BookingResponse get(@PathVariable String bookingRef) {
        return bookingService.get(bookingRef);
    }
}
