package com.skydelay.ml;

import com.skydelay.model.*;
import com.skydelay.repository.FlightRepository;
import com.skydelay.repository.WeatherRepository;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Convierte un vuelo (más su contexto: meteo, tasas históricas, congestión)
 * en un {@link FeatureVector} listo para entrar al modelo.
 *
 * Mantiene el orden estable de las features para que el modelo guardado y el
 * vector usado en predicción no se descuadren.
 */
@Component
public class FeatureExtractor {

    /** Nombres de las features categóricas one-hot. */
    private static final List<WeatherCondition> CONDITIONS = List.of(
            WeatherCondition.CLEAR,
            WeatherCondition.CLOUDS,
            WeatherCondition.RAIN,
            WeatherCondition.SNOW,
            WeatherCondition.FOG,
            WeatherCondition.THUNDERSTORM
    );

    private static final List<DayOfWeek> DAYS = List.of(DayOfWeek.values());

    private final FlightRepository flightRepository;
    private final WeatherRepository weatherRepository;

    public FeatureExtractor(FlightRepository flightRepository, WeatherRepository weatherRepository) {
        this.flightRepository = flightRepository;
        this.weatherRepository = weatherRepository;
    }

    /** Lista canónica de nombres de features (orden estable). */
    public List<String> featureNames() {
        List<String> names = new ArrayList<>();
        names.add("wind_speed_ms");
        names.add("wind_gust_ms");
        names.add("visibility_km_inv");      // 1 / (visibilidad+1) — peor visibilidad → valor más alto
        names.add("precipitation_mmh");
        names.add("temperature_c");

        for (WeatherCondition c : CONDITIONS) {
            names.add("cond_" + c.name().toLowerCase());
        }

        names.add("hour_sin");
        names.add("hour_cos");
        names.add("is_peak_hour");

        for (DayOfWeek d : DAYS) {
            names.add("dow_" + d.name().toLowerCase());
        }

        names.add("airport_hour_delay_rate");
        names.add("scheduled_congestion");   // vuelos programados ±30 min misma origen
        return List.copyOf(names);
    }

    /** Extrae el vector de features para el vuelo dado. */
    public FeatureVector extract(Flight flight) {
        WeatherObservation w = weatherRepository
                .findLatestForAirportBefore(flight.getOrigin().getIata(), flight.getScheduledDeparture())
                .orElse(neutralWeather(flight.getOrigin(), flight.getScheduledDeparture()));

        List<String> names = featureNames();
        double[] v = new double[names.size()];
        int i = 0;

        v[i++] = w.getWindSpeedMs();
        v[i++] = w.getWindGustMs();
        v[i++] = 1.0 / (w.getVisibilityKm() + 1.0);
        v[i++] = w.getPrecipitationMmH();
        v[i++] = w.getTemperatureC();

        for (WeatherCondition c : CONDITIONS) {
            v[i++] = w.getCondition() == c ? 1.0 : 0.0;
        }

        int hour = flight.getScheduledDeparture().getHour();
        double angle = 2 * Math.PI * hour / 24.0;
        v[i++] = Math.sin(angle);
        v[i++] = Math.cos(angle);
        v[i++] = isPeakHour(hour) ? 1.0 : 0.0;

        DayOfWeek dow = flight.getScheduledDeparture().getDayOfWeek();
        for (DayOfWeek d : DAYS) {
            v[i++] = dow == d ? 1.0 : 0.0;
        }

        v[i++] = airportHourDelayRate(flight.getOrigin().getIata(), hour);
        v[i++] = scheduledCongestion(flight);

        return new FeatureVector(names, v);
    }

    /** Tasa histórica de retraso en este aeropuerto en esta hora. */
    private double airportHourDelayRate(String iata, int hour) {
        long total = flightRepository.countHistoricalAtAirportHour(iata, hour);
        if (total == 0) return 0.2;             // prior suave
        long delayed = flightRepository.countDelayedAtAirportHour(iata, hour);
        return (double) delayed / total;
    }

    /**
     * Número de vuelos programados desde el mismo aeropuerto en una ventana
     * de ±30 min. Es un proxy de congestión de pista.
     */
    private double scheduledCongestion(Flight flight) {
        LocalDateTime t = flight.getScheduledDeparture();
        LocalDateTime from = t.minusMinutes(30);
        LocalDateTime to = t.plusMinutes(30);
        return flightRepository.findDeparturesFromAirport(flight.getOrigin().getIata(), from, to).size();
    }

    private boolean isPeakHour(int hour) {
        return (hour >= 7 && hour <= 9) || (hour >= 17 && hour <= 21);
    }

    /** Si no hay observación reciente, devolvemos una neutra para no romper la predicción. */
    private WeatherObservation neutralWeather(Airport airport, LocalDateTime at) {
        WeatherObservation w = new WeatherObservation();
        w.setAirport(airport);
        w.setObservedAt(at);
        w.setTemperatureC(15);
        w.setWindSpeedMs(2);
        w.setWindGustMs(3);
        w.setVisibilityKm(10);
        w.setPrecipitationMmH(0);
        w.setCondition(WeatherCondition.CLEAR);
        return w;
    }
}
