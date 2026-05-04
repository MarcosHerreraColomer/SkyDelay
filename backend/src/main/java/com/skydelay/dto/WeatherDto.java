package com.skydelay.dto;

import com.skydelay.model.WeatherCondition;
import com.skydelay.model.WeatherObservation;

import java.time.LocalDateTime;

public record WeatherDto(
        String airportIata,
        LocalDateTime observedAt,
        double temperatureC,
        double windSpeedMs,
        double windGustMs,
        double visibilityKm,
        double precipitationMmH,
        WeatherCondition condition
) {
    public static WeatherDto from(WeatherObservation w) {
        return new WeatherDto(
                w.getAirport().getIata(),
                w.getObservedAt(),
                w.getTemperatureC(),
                w.getWindSpeedMs(),
                w.getWindGustMs(),
                w.getVisibilityKm(),
                w.getPrecipitationMmH(),
                w.getCondition()
        );
    }
}
