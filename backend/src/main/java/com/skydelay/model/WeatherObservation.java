package com.skydelay.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "weather_observations", indexes = {
        @Index(name = "idx_weather_airport_time", columnList = "airport_id,observed_at")
})
public class WeatherObservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "airport_id")
    private Airport airport;

    @Column(name = "observed_at", nullable = false)
    private LocalDateTime observedAt;

    @Column(name = "temperature_c", nullable = false)
    private double temperatureC;

    @Column(name = "wind_speed_ms", nullable = false)
    private double windSpeedMs;

    @Column(name = "wind_gust_ms", nullable = false)
    private double windGustMs;

    @Column(name = "visibility_km", nullable = false)
    private double visibilityKm;

    @Column(name = "precipitation_mmh", nullable = false)
    private double precipitationMmH;

    @Enumerated(EnumType.STRING)
    @Column(name = "weather_condition", nullable = false, length = 16)
    private WeatherCondition condition;

    public Long getId() { return id; }
    public Airport getAirport() { return airport; }
    public LocalDateTime getObservedAt() { return observedAt; }
    public double getTemperatureC() { return temperatureC; }
    public double getWindSpeedMs() { return windSpeedMs; }
    public double getWindGustMs() { return windGustMs; }
    public double getVisibilityKm() { return visibilityKm; }
    public double getPrecipitationMmH() { return precipitationMmH; }
    public WeatherCondition getCondition() { return condition; }

    public void setId(Long id) { this.id = id; }
    public void setAirport(Airport v) { this.airport = v; }
    public void setObservedAt(LocalDateTime v) { this.observedAt = v; }
    public void setTemperatureC(double v) { this.temperatureC = v; }
    public void setWindSpeedMs(double v) { this.windSpeedMs = v; }
    public void setWindGustMs(double v) { this.windGustMs = v; }
    public void setVisibilityKm(double v) { this.visibilityKm = v; }
    public void setPrecipitationMmH(double v) { this.precipitationMmH = v; }
    public void setCondition(WeatherCondition v) { this.condition = v; }
}
