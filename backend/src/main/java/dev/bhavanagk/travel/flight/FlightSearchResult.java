package dev.bhavanagk.travel.flight;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record FlightSearchResult(
        Long id,
        String flightNumber,
        String airline,
        String origin,
        String destination,
        LocalDateTime departureTime,
        LocalDateTime arrivalTime,
        BigDecimal price,
        Long seatsAvailable) implements Serializable {
}
