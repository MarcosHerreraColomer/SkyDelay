package com.skydelay.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Vuelo programado. Si {@code actualDeparture} y {@code delayMinutes} están
 * informados es histórico (sirve para entrenar). Si están a null es un vuelo
 * futuro (sirve para predecir).
 */
@Entity
@Table(name = "flights", indexes = {
        @Index(name = "idx_flights_number_date", columnList = "flight_number,scheduled_departure"),
        @Index(name = "idx_flights_origin_dep", columnList = "origin_id,scheduled_departure"),
        @Index(name = "idx_flights_dest_dep", columnList = "destination_id,scheduled_departure")
})
public class Flight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "flight_number", nullable = false, length = 8)
    private String flightNumber;        // "IB3170"

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "airline_id")
    private Airline airline;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "origin_id")
    private Airport origin;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destination_id")
    private Airport destination;

    @Column(name = "scheduled_departure", nullable = false)
    private LocalDateTime scheduledDeparture;

    @Column(name = "scheduled_arrival", nullable = false)
    private LocalDateTime scheduledArrival;

    @Column(name = "actual_departure")
    private LocalDateTime actualDeparture;          // null si aún no salió

    @Column(name = "delay_minutes")
    private Integer delayMinutes;                   // null si aún no salió

    public Long getId() { return id; }
    public String getFlightNumber() { return flightNumber; }
    public Airline getAirline() { return airline; }
    public Airport getOrigin() { return origin; }
    public Airport getDestination() { return destination; }
    public LocalDateTime getScheduledDeparture() { return scheduledDeparture; }
    public LocalDateTime getScheduledArrival() { return scheduledArrival; }
    public LocalDateTime getActualDeparture() { return actualDeparture; }
    public Integer getDelayMinutes() { return delayMinutes; }

    public void setId(Long id) { this.id = id; }
    public void setFlightNumber(String v) { this.flightNumber = v; }
    public void setAirline(Airline v) { this.airline = v; }
    public void setOrigin(Airport v) { this.origin = v; }
    public void setDestination(Airport v) { this.destination = v; }
    public void setScheduledDeparture(LocalDateTime v) { this.scheduledDeparture = v; }
    public void setScheduledArrival(LocalDateTime v) { this.scheduledArrival = v; }
    public void setActualDeparture(LocalDateTime v) { this.actualDeparture = v; }
    public void setDelayMinutes(Integer v) { this.delayMinutes = v; }

    /** ¿Es histórico (etiquetado)? */
    public boolean isHistorical() {
        return delayMinutes != null;
    }

    /** ¿Etiqueta positiva (retraso ≥ 15 min)? Solo válido si es histórico. */
    public boolean isDelayed() {
        return delayMinutes != null && delayMinutes >= 15;
    }
}
