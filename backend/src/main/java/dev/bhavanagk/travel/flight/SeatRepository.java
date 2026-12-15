package dev.bhavanagk.travel.flight;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    List<Seat> findByFlight_Id(Long flightId);

    /** SELECT ... FOR UPDATE: concurrent bookings of the same seat queue up here. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Seat s where s.flight.id = :flightId and s.seatNumber = :seatNumber")
    Optional<Seat> findForUpdate(@Param("flightId") Long flightId, @Param("seatNumber") String seatNumber);
}
