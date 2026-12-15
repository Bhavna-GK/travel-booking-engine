package dev.bhavanagk.travel.flight;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.bhavanagk.travel.common.NotFoundException;
import dev.bhavanagk.travel.config.CacheConfig;

@Service
public class FlightService {

    private static final Comparator<SeatView> SEAT_ORDER = Comparator
            .comparingInt((SeatView s) -> Integer.parseInt(s.seatNumber().replaceAll("\\D", "")))
            .thenComparing(s -> s.seatNumber().replaceAll("\\d", ""));

    private final FlightRepository flightRepository;
    private final SeatRepository seatRepository;

    public FlightService(FlightRepository flightRepository, SeatRepository seatRepository) {
        this.flightRepository = flightRepository;
        this.seatRepository = seatRepository;
    }

    @Cacheable(cacheNames = CacheConfig.FLIGHT_SEARCH, key = "#origin + ':' + #destination + ':' + #date")
    @Transactional(readOnly = true)
    public List<FlightSearchResult> search(String origin, String destination, LocalDate date) {
        return flightRepository.search(origin, destination,
                date.atStartOfDay(), date.plusDays(1).atStartOfDay(), SeatStatus.AVAILABLE);
    }

    @Transactional(readOnly = true)
    public List<SeatView> seatMap(Long flightId) {
        if (!flightRepository.existsById(flightId)) {
            throw new NotFoundException("Flight " + flightId + " not found");
        }
        return seatRepository.findByFlight_Id(flightId).stream()
                .map(s -> new SeatView(s.getSeatNumber(), s.getStatus()))
                .sorted(SEAT_ORDER)
                .toList();
    }
}
