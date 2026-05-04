package com.skydelay.seed;

import com.skydelay.config.SkyDelayProperties;
import com.skydelay.model.*;
import com.skydelay.repository.AirlineRepository;
import com.skydelay.repository.AirportRepository;
import com.skydelay.repository.FlightRepository;
import com.skydelay.repository.WeatherRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Genera datos sintéticos para que el TFG arranque "con vida":
 * histórico de vuelos con patrones realistas y observaciones meteo.
 *
 * Patrones que se inyectan a propósito (para que la regresión logística los aprenda):
 *  - Más retraso en hora punta de mañana y tarde-noche.
 *  - Más retraso con viento alto, lluvia o tormenta.
 *  - Aerolíneas y aeropuertos con tasas base distintas.
 *  - Pequeño efecto de ruta y día de la semana.
 */
@Component
public class SyntheticDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SyntheticDataSeeder.class);

    private final SkyDelayProperties props;
    private final AirportRepository airports;
    private final AirlineRepository airlines;
    private final FlightRepository flights;
    private final WeatherRepository weather;

    public SyntheticDataSeeder(SkyDelayProperties props,
                               AirportRepository airports,
                               AirlineRepository airlines,
                               FlightRepository flights,
                               WeatherRepository weather) {
        this.props = props;
        this.airports = airports;
        this.airlines = airlines;
        this.flights = flights;
        this.weather = weather;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!props.getSeed().isEnabled()) return;
        if (flights.count() > 0) {
            log.info("Seed saltado: ya hay {} vuelos en BD", flights.count());
            return;
        }

        List<Airport> aps = airports.findAll();
        List<Airline> als = airlines.findAll();
        if (aps.isEmpty() || als.isEmpty()) {
            log.warn("No hay catálogo, abortar seed");
            return;
        }

        Random rng = new Random(2026);
        int target = props.getSeed().getFlights();

        // Generamos meteo durante 60 días para los 10 aeropuertos (cada hora)
        log.info("Generando meteo sintética...");
        LocalDateTime weatherStart = LocalDateTime.now().minusDays(60).withMinute(0).withSecond(0).withNano(0);
        List<WeatherObservation> wos = new ArrayList<>();
        for (Airport ap : aps) {
            // tendencia base por aeropuerto (los del norte un poco peor)
            double baseWind = isNorthish(ap) ? 4.5 : 2.5;
            double baseRain = isNorthish(ap) ? 0.4 : 0.1;
            for (int h = 0; h < 60 * 24; h++) {
                LocalDateTime t = weatherStart.plusHours(h);
                WeatherObservation w = new WeatherObservation();
                w.setAirport(ap);
                w.setObservedAt(t);
                w.setTemperatureC(roundOne(8 + 12 * Math.sin(h / 24.0 / 7.0) + rng.nextGaussian() * 3));
                w.setWindSpeedMs(roundOne(Math.max(0, baseWind + rng.nextGaussian() * 2)));
                w.setWindGustMs(roundOne(w.getWindSpeedMs() + Math.max(0, rng.nextGaussian() * 1.5 + 1)));
                w.setVisibilityKm(roundOne(Math.max(0.5, 10 + rng.nextGaussian() * 2.5)));
                w.setPrecipitationMmH(roundOne(Math.max(0, baseRain + rng.nextGaussian() * 0.6)));
                w.setCondition(pickCondition(rng, w.getPrecipitationMmH(), w.getVisibilityKm()));
                wos.add(w);
            }
        }
        weather.saveAll(wos);
        log.info("Meteo: {} observaciones", wos.size());

        // Índice {airportId -> [observaciones ordenadas por tiempo]} para lookups rápidos
        Map<Long, List<WeatherObservation>> weatherByAirport = new HashMap<>();
        for (WeatherObservation w : wos) {
            weatherByAirport.computeIfAbsent(w.getAirport().getId(), k -> new ArrayList<>()).add(w);
        }

        // Vuelos históricos en los últimos 60 días con patrones controlados
        log.info("Generando {} vuelos sintéticos...", target);
        List<Flight> batch = new ArrayList<>();
        for (int i = 0; i < target; i++) {
            Airport origin = aps.get(rng.nextInt(aps.size()));
            Airport dest;
            do { dest = aps.get(rng.nextInt(aps.size())); } while (dest.getId().equals(origin.getId()));
            Airline al = als.get(rng.nextInt(als.size()));

            int dayBack = rng.nextInt(60);
            int hour = pickHourBiased(rng);            // distribución con picos
            int minute = rng.nextInt(60);
            LocalDateTime sched = LocalDateTime.now()
                    .minusDays(dayBack)
                    .withHour(hour).withMinute(minute).withSecond(0).withNano(0);

            // meteo más cercana (lookup en el índice por aeropuerto)
            WeatherObservation w = nearestWeather(weatherByAirport.get(origin.getId()), origin, sched);

            Flight f = new Flight();
            f.setFlightNumber(al.getIata() + (1000 + rng.nextInt(8999)));
            f.setAirline(al);
            f.setOrigin(origin);
            f.setDestination(dest);
            f.setScheduledDeparture(sched);
            f.setScheduledArrival(sched.plusMinutes(60 + rng.nextInt(120)));

            // Probabilidad de retraso ≥ 15 min como combinación lineal de factores
            double logit = -1.5
                    + (isPeakHour(hour) ? 0.7 : 0)
                    + (hour >= 22 || hour <= 5 ? 0.5 : 0)
                    + (w.getCondition() == WeatherCondition.RAIN ? 0.4 : 0)
                    + (w.getCondition() == WeatherCondition.SNOW ? 1.2 : 0)
                    + (w.getCondition() == WeatherCondition.FOG ? 0.8 : 0)
                    + (w.getCondition() == WeatherCondition.THUNDERSTORM ? 1.5 : 0)
                    + 0.05 * w.getWindGustMs()
                    + 0.6 * Math.max(0, w.getPrecipitationMmH() - 0.5)
                    + airlinePenalty(al)
                    + airportPenalty(origin)
                    + (sched.getDayOfWeek().getValue() == 5 ? 0.25 : 0);   // viernes peor
            double p = sigmoid(logit);
            boolean delayed = rng.nextDouble() < p;
            int delay = delayed
                    ? 15 + (int) Math.round(Math.abs(rng.nextGaussian()) * 25)   // 15..~80
                    : (int) Math.round(rng.nextDouble() * 14);                   // 0..14

            f.setDelayMinutes(delay);
            f.setActualDeparture(sched.plusMinutes(delay));
            batch.add(f);

            if (batch.size() >= 500) {
                flights.saveAll(batch);
                batch.clear();
            }
        }
        if (!batch.isEmpty()) flights.saveAll(batch);
        log.info("Seed completado.");
    }

    // ---------- helpers ----------

    private static boolean isNorthish(Airport a) {
        return a.getLatitude() > 40.5;
    }

    private static double airlinePenalty(Airline a) {
        return switch (a.getIata()) {
            case "FR" -> 0.35;       // Ryanair típicamente peor en este dataset sintético
            case "VY" -> 0.15;
            case "IB" -> -0.05;
            default   -> 0.0;
        };
    }

    private static double airportPenalty(Airport a) {
        return switch (a.getIata()) {
            case "MAD", "BCN" -> 0.20;   // hubs más congestionados
            case "PMI", "AGP" -> 0.10;
            default            -> 0.0;
        };
    }

    private static int pickHourBiased(Random rng) {
        // Bias hacia 7-9 y 17-21
        double r = rng.nextDouble();
        if (r < 0.25) return 7 + rng.nextInt(3);
        if (r < 0.55) return 17 + rng.nextInt(5);
        if (r < 0.75) return 10 + rng.nextInt(7);
        return rng.nextInt(24);
    }

    private static boolean isPeakHour(int h) {
        return (h >= 7 && h <= 9) || (h >= 17 && h <= 21);
    }

    private static WeatherCondition pickCondition(Random rng, double precip, double visKm) {
        if (precip > 1.5) return rng.nextDouble() < 0.15 ? WeatherCondition.THUNDERSTORM : WeatherCondition.RAIN;
        if (precip > 0.2) return WeatherCondition.RAIN;
        if (visKm < 2.0)  return WeatherCondition.FOG;
        double r = rng.nextDouble();
        if (r < 0.55) return WeatherCondition.CLEAR;
        if (r < 0.95) return WeatherCondition.CLOUDS;
        return WeatherCondition.SNOW;
    }

    private static double sigmoid(double z) {
        return 1.0 / (1.0 + Math.exp(-z));
    }

    private static double roundOne(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    /** Saca de la lista la observación de meteo más próxima a {@code at}. */
    private static WeatherObservation nearestWeather(List<WeatherObservation> obs, Airport airport, LocalDateTime at) {
        WeatherObservation best = null;
        long bestDiff = Long.MAX_VALUE;
        if (obs != null) {
            for (WeatherObservation w : obs) {
                long diff = Math.abs(java.time.Duration.between(w.getObservedAt(), at).toMinutes());
                if (diff < bestDiff) { bestDiff = diff; best = w; }
            }
        }
        if (best != null) return best;
        // fallback neutro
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
