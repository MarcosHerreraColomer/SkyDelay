package com.skydelay.repository;

import com.skydelay.model.WeatherObservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface WeatherRepository extends JpaRepository<WeatherObservation, Long> {

    @Query("""
           select w from WeatherObservation w
           where w.airport.iata = :iata
             and w.observedAt <= :at
           order by w.observedAt desc
           limit 1
           """)
    Optional<WeatherObservation> findLatestForAirportBefore(@Param("iata") String iata,
                                                            @Param("at") LocalDateTime at);
}
