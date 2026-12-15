package dev.bhavanagk.travel.common;

public class SeatUnavailableException extends RuntimeException {
    public SeatUnavailableException(String seatNumber) {
        super("Seat " + seatNumber + " is no longer available");
    }
}
