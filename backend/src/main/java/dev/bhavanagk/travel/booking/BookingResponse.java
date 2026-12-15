package dev.bhavanagk.travel.booking;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BookingResponse(
        String bookingRef,
        BookingStatus status,
        String flightNumber,
        String airline,
        String origin,
        String destination,
        LocalDateTime departureTime,
        String seatNumber,
        String passengerName,
        String email,
        BigDecimal amount,
        LocalDateTime createdAt) {

    static BookingResponse from(Booking b) {
        return new BookingResponse(
                b.getBookingRef(),
                b.getStatus(),
                b.getFlight().getFlightNumber(),
                b.getFlight().getAirline(),
                b.getFlight().getOrigin(),
                b.getFlight().getDestination(),
                b.getFlight().getDepartureTime(),
                b.getSeat().getSeatNumber(),
                b.getPassengerName(),
                b.getEmail(),
                b.getAmount(),
                b.getCreatedAt());
    }
}
