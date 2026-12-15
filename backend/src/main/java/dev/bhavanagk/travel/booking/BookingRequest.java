package dev.bhavanagk.travel.booking;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BookingRequest(
        @NotNull Long flightId,
        @NotBlank @Pattern(regexp = "^[1-9][0-9]?[A-Fa-f]$", message = "must look like 3C") String seatNumber,
        @NotBlank @Size(max = 100) String passengerName,
        @NotBlank @Email @Size(max = 150) String email) {
}
