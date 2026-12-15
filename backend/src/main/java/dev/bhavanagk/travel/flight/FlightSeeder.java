package dev.bhavanagk.travel.flight;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Generates demo flights so the app always has something to search.
 * Runs at startup and every night, filling any missing days in the next N days.
 * Data is deterministic: the same route and slot always gets the same flight number, time and price.
 */
@Component
public class FlightSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FlightSeeder.class);

    private record Slot(LocalTime time, String airline, String code) { }

    private static final List<Slot> SLOTS = List.of(
            new Slot(LocalTime.of(6, 30), "Aurora Air", "AU"),
            new Slot(LocalTime.of(18, 45), "Monsoon Jet", "MJ"));

    private static final String INSERT_FLIGHT = """
            insert into flight (flight_number, airline, origin, destination, departure_time, arrival_time, price)
            values (?, ?, ?, ?, ?, ?, ?)
            """;

    /** 5 rows x 6 seats (A-F) for every flight departing on the given day. */
    private static final String INSERT_SEATS = """
            insert into seat (flight_id, seat_number, status)
            select f.id, r::text || c, 'AVAILABLE'
            from flight f
            cross join generate_series(1, 5) as r
            cross join unnest(array['A','B','C','D','E','F']) as c
            where f.departure_time >= ? and f.departure_time < ?
            """;

    private final JdbcTemplate jdbc;
    private final FlightRepository flightRepository;
    private final int seedDays;

    public FlightSeeder(JdbcTemplate jdbc, FlightRepository flightRepository,
                        @Value("${app.seed-days:31}") int seedDays) {
        this.jdbc = jdbc;
        this.flightRepository = flightRepository;
        this.seedDays = seedDays;
    }

    @Override
    public void run(ApplicationArguments args) {
        seed();
    }

    @Scheduled(cron = "0 5 0 * * *")
    public void seed() {
        LocalDate today = LocalDate.now();
        int created = 0;
        for (int d = 0; d < seedDays; d++) {
            LocalDate date = today.plusDays(d);
            LocalDateTime start = date.atStartOfDay();
            LocalDateTime end = date.plusDays(1).atStartOfDay();
            if (flightRepository.existsByDepartureTimeGreaterThanEqualAndDepartureTimeLessThan(start, end)) {
                continue;
            }
            created += seedDay(date, start, end);
        }
        if (created > 0) {
            log.info("Seeded {} flights for the next {} days", created, seedDays);
        }
    }

    private int seedDay(LocalDate date, LocalDateTime start, LocalDateTime end) {
        List<Object[]> rows = new ArrayList<>();
        int routeIndex = 0;
        for (Airport from : Airport.ALL) {
            for (Airport to : Airport.ALL) {
                if (from.equals(to)) {
                    continue;
                }
                int hash = Math.floorMod((from.code() + to.code()).hashCode(), 1000);
                int durationMinutes = 75 + hash % 90;
                for (int s = 0; s < SLOTS.size(); s++) {
                    Slot slot = SLOTS.get(s);
                    LocalDateTime departure = date.atTime(slot.time());
                    BigDecimal price = BigDecimal.valueOf(3500L + (hash % 40) * 100L + s * 450L);
                    rows.add(new Object[] {
                            slot.code() + String.format("%03d", 100 + routeIndex * 2 + s),
                            slot.airline(),
                            from.code(),
                            to.code(),
                            Timestamp.valueOf(departure),
                            Timestamp.valueOf(departure.plusMinutes(durationMinutes)),
                            price
                    });
                }
                routeIndex++;
            }
        }
        jdbc.batchUpdate(INSERT_FLIGHT, rows);
        jdbc.update(INSERT_SEATS, Timestamp.valueOf(start), Timestamp.valueOf(end));
        return rows.size();
    }
}
