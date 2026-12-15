package dev.bhavanagk.travel.flight;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import dev.bhavanagk.travel.common.SeatUnavailableException;

@Entity
@Table(name = "seat")
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "flight_id")
    private Flight flight;

    @Column(name = "seat_number", nullable = false)
    private String seatNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SeatStatus status;

    protected Seat() {
    }

    public Seat(Flight flight, String seatNumber, SeatStatus status) {
        this.flight = flight;
        this.seatNumber = seatNumber;
        this.status = status;
    }

    /** Must only be called while holding a write lock on this row. */
    public void book() {
        if (status != SeatStatus.AVAILABLE) {
            throw new SeatUnavailableException(seatNumber);
        }
        status = SeatStatus.BOOKED;
    }

    public Long getId() { return id; }
    public Flight getFlight() { return flight; }
    public String getSeatNumber() { return seatNumber; }
    public SeatStatus getStatus() { return status; }
}
