package com.skydelay.repository;

import com.skydelay.model.Prediction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {

    @Query("""
           select p from Prediction p
           where p.flight.id = :flightId
           order by p.createdAt desc
           limit 1
           """)
    Optional<Prediction> findLatestByFlightId(@Param("flightId") Long flightId);
}
