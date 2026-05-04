package com.skydelay.service;

import com.skydelay.dto.FlightDto;
import com.skydelay.model.Flight;
import com.skydelay.repository.FlightRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class FlightSearchService {

    private final FlightRepository flights;

    public FlightSearchService(FlightRepository flights) {
        this.flights = flights;
    }

    public List<FlightDto> searchByNumber(String flightNumber, LocalDate date) {
        LocalDateTime from = date.atStartOfDay();
        LocalDateTime to   = date.atTime(LocalTime.MAX);
        return flights.findByFlightNumberIgnoreCaseAndScheduledDepartureBetweenOrderByScheduledDepartureAsc(
                flightNumber, from, to).stream().map(FlightDto::from).toList();
    }

    public List<FlightDto> departuresByAirport(String iata, LocalDateTime from, LocalDateTime to) {
        List<Flight> list = flights.findDeparturesFromAirport(iata, from, to);
        return list.stream().map(FlightDto::from).toList();
    }
}
