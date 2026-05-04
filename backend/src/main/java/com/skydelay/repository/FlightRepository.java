package com.skydelay.repository;

import com.skydelay.model.Flight;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface FlightRepository extends JpaRepository<Flight, Long> {

    List<Flight> findByFlightNumberIgnoreCaseAndScheduledDepartureBetweenOrderByScheduledDepartureAsc(
            String flightNumber, LocalDateTime from, LocalDateTime to);

    @Query("""
           select f from Flight f
           where f.origin.iata = :iata
             and f.scheduledDeparture between :from and :to
           order by f.scheduledDeparture asc
           """)
    List<Flight> findDeparturesFromAirport(@Param("iata") String iata,
                                           @Param("from") LocalDateTime from,
                                           @Param("to") LocalDateTime to);

    @Query("""
           select f from Flight f
           where f.delayMinutes is not null
           """)
    List<Flight> findAllHistorical();

    @Query("""
           select count(f) from Flight f
           where f.origin.iata = :iata
             and hour(f.scheduledDeparture) = :hour
             and f.delayMinutes is not null
           """)
    long countHistoricalAtAirportHour(@Param("iata") String iata, @Param("hour") int hour);

    @Query("""
           select count(f) from Flight f
           where f.origin.iata = :iata
             and hour(f.scheduledDeparture) = :hour
             and f.delayMinutes >= 15
           """)
    long countDelayedAtAirportHour(@Param("iata") String iata, @Param("hour") int hour);
}
