package dev.bhavanagk.travel.booking;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.PageRequest;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import dev.bhavanagk.travel.common.SeatUnavailableException;
import dev.bhavanagk.travel.flight.FlightRepository;

/**
 * Runs against a real PostgreSQL in Docker (Testcontainers), because row locking
 * can only be proven against the real database.
 */
@SpringBootTest(properties = "spring.cache.type=none")
@Testcontainers
class BookingConcurrencyTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    BookingService bookingService;

    @Autowired
    FlightRepository flightRepository;

    @Test
    void tenPeopleRaceForTheSameSeatAndExactlyOneWins() throws Exception {
        Long flightId = anyFlightId();
        int people = 10;
        ExecutorService pool = Executors.newFixedThreadPool(people);
        CountDownLatch startGun = new CountDownLatch(1);
        AtomicInteger confirmed = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < people; i++) {
            int n = i;
            futures.add(pool.submit(() -> {
                startGun.await();
                try {
                    bookingService.book(UUID.randomUUID().toString(),
                            new BookingRequest(flightId, "1A", "Passenger " + n, "p" + n + "@example.com"));
                    confirmed.incrementAndGet();
                } catch (SeatUnavailableException e) {
                    rejected.incrementAndGet();
                }
                return null;
            }));
        }
        startGun.countDown();
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(confirmed.get()).isEqualTo(1);
        assertThat(rejected.get()).isEqualTo(people - 1);
    }

    @Test
    void retryingWithTheSameKeyReturnsTheSameBooking() {
        Long flightId = anyFlightId();
        BookingRequest request = new BookingRequest(flightId, "2B", "Asha", "asha@example.com");

        BookingResult first = bookingService.book("retry-key-1", request);
        BookingResult retry = bookingService.book("retry-key-1", request);

        assertThat(first.replayed()).isFalse();
        assertThat(retry.replayed()).isTrue();
        assertThat(retry.booking().bookingRef()).isEqualTo(first.booking().bookingRef());
    }

    private Long anyFlightId() {
        return flightRepository.findAll(PageRequest.of(0, 1)).getContent().get(0).getId();
    }
}
