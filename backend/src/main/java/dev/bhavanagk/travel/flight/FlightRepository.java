package dev.bhavanagk.travel.flight;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FlightRepository extends JpaRepository<Flight, Long> {

    @Query("""
            select new dev.bhavanagk.travel.flight.FlightSearchResult(
                f.id, f.flightNumber, f.airline, f.origin, f.destination,
                f.departureTime, f.arrivalTime, f.price,
                (select count(s) from Seat s where s.flight = f and s.status = :available))
            from Flight f
            where f.origin = :origin
              and f.destination = :destination
              and f.departureTime >= :start
              and f.departureTime < :end
            order by f.departureTime
            """)
    List<FlightSearchResult> search(@Param("origin") String origin,
                                    @Param("destination") String destination,
                                    @Param("start") LocalDateTime start,
                                    @Param("end") LocalDateTime end,
                                    @Param("available") SeatStatus available);

    boolean existsByDepartureTimeGreaterThanEqualAndDepartureTimeLessThan(LocalDateTime start, LocalDateTime end);
}
