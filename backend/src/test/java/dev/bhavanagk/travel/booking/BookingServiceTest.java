package dev.bhavanagk.travel.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import dev.bhavanagk.travel.common.IdempotencyConflictException;
import dev.bhavanagk.travel.common.SeatUnavailableException;
import dev.bhavanagk.travel.flight.Flight;
import dev.bhavanagk.travel.flight.Seat;
import dev.bhavanagk.travel.flight.SeatRepository;
import dev.bhavanagk.travel.flight.SeatStatus;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    BookingRepository bookingRepository;

    @Mock
    SeatRepository seatRepository;

    @InjectMocks
    BookingService bookingService;

    Flight flight;

    @BeforeEach
    void setUp() {
        flight = new Flight("AU100", "Aurora Air", "BLR", "DEL",
                LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(1).plusHours(2),
                new BigDecimal("4500.00"));
        ReflectionTestUtils.setField(flight, "id", 1L);
    }

    @Test
    void retryWithSameKeyReturnsOriginalBookingWithoutLockingSeat() {
        Seat seat = new Seat(flight, "3C", SeatStatus.BOOKED);
        Booking existing = new Booking("TBABC123", "key-1", flight, seat, "Asha", "asha@example.com",
                flight.getPrice());
        when(bookingRepository.findByIdempotencyKey("key-1")).thenReturn(Optional.of(existing));

        BookingResult result = bookingService.book("key-1", new BookingRequest(1L, "3C", "Asha", "asha@example.com"));

        assertThat(result.replayed()).isTrue();
        assertThat(result.booking().bookingRef()).isEqualTo("TBABC123");
        verify(seatRepository, never()).findForUpdate(any(), any());
    }

    @Test
    void sameKeyForDifferentSeatIsRejected() {
        Seat seat = new Seat(flight, "3C", SeatStatus.BOOKED);
        Booking existing = new Booking("TBABC123", "key-1", flight, seat, "Asha", "asha@example.com",
                flight.getPrice());
        when(bookingRepository.findByIdempotencyKey("key-1")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() ->
                bookingService.book("key-1", new BookingRequest(1L, "4D", "Asha", "asha@example.com")))
                .isInstanceOf(IdempotencyConflictException.class);
    }

    @Test
    void bookedSeatCannotBeBookedAgain() {
        when(bookingRepository.findByIdempotencyKey("key-2")).thenReturn(Optional.empty());
        when(seatRepository.findForUpdate(1L, "3C")).thenReturn(Optional.of(new Seat(flight, "3C", SeatStatus.BOOKED)));

        assertThatThrownBy(() ->
                bookingService.book("key-2", new BookingRequest(1L, "3c", "Ravi", "ravi@example.com")))
                .isInstanceOf(SeatUnavailableException.class);
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void missingKeyIsRejected() {
        assertThatThrownBy(() ->
                bookingService.book(" ", new BookingRequest(1L, "3C", "Ravi", "ravi@example.com")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
