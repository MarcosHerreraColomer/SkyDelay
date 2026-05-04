package com.skydelay.repository;

import com.skydelay.model.Airport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AirportRepository extends JpaRepository<Airport, Long> {

    Optional<Airport> findByIataIgnoreCase(String iata);

    List<Airport> findTop10ByIataContainingIgnoreCaseOrIcaoContainingIgnoreCaseOrCityContainingIgnoreCaseOrNameContainingIgnoreCaseOrderByIataAsc(
            String iata, String icao, String city, String name);
}
