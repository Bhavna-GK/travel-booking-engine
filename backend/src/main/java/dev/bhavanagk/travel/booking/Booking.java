package dev.bhavanagk.travel.booking;

import java.math.BigDecimal;
import java.time.LocalDateTime;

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

import dev.bhavanagk.travel.flight.Flight;
import dev.bhavanagk.travel.flight.Seat;

@Entity
@Table(name = "booking")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_ref", nullable = false, unique = true)
    private String bookingRef;

    @Column(name = "idempotency_key", nullable = false, unique = true)
    private String idempotencyKey;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "flight_id")
    private Flight flight;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_id")
    private Seat seat;

    @Column(name = "passenger_name", nullable = false)
    private String passengerName;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected Booking() {
    }

    public Booking(String bookingRef, String idempotencyKey, Flight flight, Seat seat,
                   String passengerName, String email, BigDecimal amount) {
        this.bookingRef = bookingRef;
        this.idempotencyKey = idempotencyKey;
        this.flight = flight;
        this.seat = seat;
        this.passengerName = passengerName;
        this.email = email;
        this.amount = amount;
        this.status = BookingStatus.CONFIRMED;
        this.createdAt = LocalDateTime.now();
    }

    /** True if this booking was made for the same flight and seat as the request. */
    boolean matches(BookingRequest request) {
        return flight.getId().equals(request.flightId())
                && seat.getSeatNumber().equalsIgnoreCase(request.seatNumber());
    }

    public Long getId() { return id; }
    public String getBookingRef() { return bookingRef; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Flight getFlight() { return flight; }
    public Seat getSeat() { return seat; }
    public String getPassengerName() { return passengerName; }
    public String getEmail() { return email; }
    public BigDecimal getAmount() { return amount; }
    public BookingStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
