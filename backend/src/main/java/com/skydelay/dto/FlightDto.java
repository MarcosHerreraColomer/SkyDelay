package com.skydelay.dto;

import com.skydelay.model.Flight;

import java.time.LocalDateTime;

public record FlightDto(
        Long id,
        String flightNumber,
        String airlineIata,
        String airlineName,
        AirportDto origin,
        AirportDto destination,
        LocalDateTime scheduledDeparture,
        LocalDateTime scheduledArrival,
        LocalDateTime actualDeparture,
        Integer delayMinutes
) {
    public static FlightDto from(Flight f) {
        return new FlightDto(
                f.getId(),
                f.getFlightNumber(),
                f.getAirline().getIata(),
                f.getAirline().getName(),
                AirportDto.from(f.getOrigin()),
                AirportDto.from(f.getDestination()),
                f.getScheduledDeparture(),
                f.getScheduledArrival(),
                f.getActualDeparture(),
                f.getDelayMinutes()
        );
    }
}
