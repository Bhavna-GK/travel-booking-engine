package dev.bhavanagk.travel.flight;

import java.util.List;

public record Airport(String code, String city) {

    public static final List<Airport> ALL = List.of(
            new Airport("BLR", "Bengaluru"),
            new Airport("DEL", "Delhi"),
            new Airport("BOM", "Mumbai"),
            new Airport("MAA", "Chennai"),
            new Airport("HYD", "Hyderabad"),
            new Airport("CCU", "Kolkata"));

    public static boolean isKnown(String code) {
        return ALL.stream().anyMatch(a -> a.code().equals(code));
    }
}
