package com.skydelay.controller;

import com.skydelay.dto.LiveMetarDto;
import com.skydelay.dto.WeatherDto;
import com.skydelay.repository.WeatherRepository;
import com.skydelay.service.MetarService;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/weather")
public class WeatherController {

    private final WeatherRepository weather;
    private final MetarService metarService;

    public WeatherController(WeatherRepository weather, MetarService metarService) {
        this.weather = weather;
        this.metarService = metarService;
    }

    // =========================================================================
    // Datos meteorológicos internos (base de datos local / sintéticos)
    // =========================================================================

    /**
     * Devuelve el último dato meteorológico local del aeropuerto.
     * GET /api/weather/{iata}/current
     */
    @GetMapping("/{iata}/current")
    @Transactional(readOnly = true)
    public ResponseEntity<WeatherDto> current(@PathVariable String iata) {
        return weather.findLatestForAirportBefore(iata.toUpperCase(), LocalDateTime.now())
                .map(WeatherDto::from)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // =========================================================================
    // Datos METAR reales — aviationweather.gov (API pública, sin key)
    // =========================================================================

    /**
     * Devuelve el METAR real y actual del aeropuerto indicado por código ICAO (4 letras)
     * o IATA (3 letras, se convierte automáticamente).
     *
     * <p>GET /api/weather/{icao}/metar
     *
     * <p>Ejemplos:
     * <pre>
     *   GET /api/weather/LEMD/metar   → Madrid-Barajas
     *   GET /api/weather/MAD/metar    → Madrid-Barajas (conversión IATA→ICAO automática)
     *   GET /api/weather/EGLL/metar   → London Heathrow
     * </pre>
     */
    @GetMapping("/{code}/metar")
    public ResponseEntity<LiveMetarDto> metar(@PathVariable String code) {
        String icao = code.toUpperCase().trim();

        // Si es IATA (3 letras), convertir a ICAO automáticamente
        if (icao.length() == 3) {
            icao = MetarService.iataToIcao(icao);
        }

        return metarService.getMetarByIcao(icao)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * Devuelve METAR en tiempo real para múltiples aeropuertos en una sola llamada.
     * Acepta códigos ICAO separados por coma.
     *
     * <p>GET /api/weather/metar/batch?icaos=LEMD,LEBL,LEPA
     */
    @GetMapping("/metar/batch")
    public List<LiveMetarDto> metarBatch(@RequestParam("icaos") String icaos) {
        List<String> codes = List.of(icaos.toUpperCase().split(","))
                .stream()
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
        return metarService.getMetarListByIcao(codes);
    }

    /**
     * Devuelve METAR de todos los aeropuertos dentro de un bounding box geográfico.
     *
     * <p>GET /api/weather/metar/bbox?minLat=36&minLon=-9&maxLat=44&maxLon=5
     * (cubre aproximadamente la Península Ibérica)
     */
    @GetMapping("/metar/bbox")
    public List<LiveMetarDto> metarBbox(
            @RequestParam double minLat,
            @RequestParam double minLon,
            @RequestParam double maxLat,
            @RequestParam double maxLon) {
        return metarService.getMetarByBbox(minLat, minLon, maxLat, maxLon);
    }
}
