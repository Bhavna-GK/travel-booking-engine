package dev.bhavanagk.travel.flight;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class FlightController {

    private final FlightService flightService;

    public FlightController(FlightService flightService) {
        this.flightService = flightService;
    }

    @GetMapping("/airports")
    public List<Airport> airports() {
        return Airport.ALL;
    }

    @GetMapping("/flights/search")
    public List<FlightSearchResult> search(@RequestParam String from,
                                           @RequestParam String to,
                                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        String origin = from.trim().toUpperCase(Locale.ROOT);
        String destination = to.trim().toUpperCase(Locale.ROOT);
        if (!Airport.isKnown(origin) || !Airport.isKnown(destination)) {
            throw new IllegalArgumentException("Unknown airport code");
        }
        if (origin.equals(destination)) {
            throw new IllegalArgumentException("Origin and destination must be different");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Travel date cannot be in the past");
        }
        return flightService.search(origin, destination, date);
    }

    @GetMapping("/flights/{id}/seats")
    public List<SeatView> seats(@PathVariable Long id) {
        return flightService.seatMap(id);
    }
}
