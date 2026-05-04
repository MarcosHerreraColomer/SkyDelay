package com.skydelay.controller;

import com.skydelay.dto.FlightDetailDto;
import com.skydelay.dto.FlightDto;
import com.skydelay.dto.LiveFlightDto;
import com.skydelay.service.ExternalFlightService;
import com.skydelay.service.FlightSearchService;
import com.skydelay.service.PredictionService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/flights")
public class FlightController {

    private final FlightSearchService search;
    private final PredictionService predictionService;
    private final ExternalFlightService externalFlightService;

    public FlightController(FlightSearchService search,
                            PredictionService predictionService,
                            ExternalFlightService externalFlightService) {
        this.search = search;
        this.predictionService = predictionService;
        this.externalFlightService = externalFlightService;
    }

    // =========================================================================
    // Vuelos internos (base de datos local)
    // =========================================================================

    @GetMapping("/search")
    public List<FlightDto> searchByNumber(@RequestParam("flightNumber") String number,
                                          @RequestParam(value = "date", required = false)
                                          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        if (date == null) date = LocalDate.now();
        return search.searchByNumber(number, date);
    }

    @GetMapping("/by-airport/{iata}")
    public List<FlightDto> byAirport(@PathVariable String iata,
                                     @RequestParam(value = "from", required = false)
                                     @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
                                     @RequestParam(value = "to", required = false)
                                     @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        if (from == null) from = LocalDate.now().atStartOfDay();
        if (to == null)   to   = LocalDate.now().atTime(LocalTime.MAX);
        return search.departuresByAirport(iata.toUpperCase(), from, to);
    }

    @GetMapping("/{id}")
    public ResponseEntity<FlightDetailDto> detail(@PathVariable Long id) {
        return predictionService.getFlightDetail(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // =========================================================================
    // Vuelos en tiempo real — AviationStack
    // =========================================================================

    /**
     * Busca vuelos reales en tiempo real usando la API de AviationStack.
     *
     * <p>Parámetros de búsqueda (al menos uno requerido):
     * <ul>
     *   <li>{@code flightIata}  – número IATA del vuelo (ej. "IB3456")</li>
     *   <li>{@code depIata}     – IATA del aeropuerto de salida (ej. "MAD")</li>
     *   <li>{@code arrIata}     – IATA del aeropuerto de llegada (ej. "BCN")</li>
     *   <li>{@code airlineIata} – código IATA de la aerolínea (ej. "IB")</li>
     *   <li>{@code status}      – filtro de estado: scheduled, active, landed, cancelled</li>
     * </ul>
     *
     * <p>Ejemplos:
     * <pre>
     *   GET /api/flights/live?flightIata=IB3456
     *   GET /api/flights/live?depIata=MAD&arrIata=BCN&status=active
     *   GET /api/flights/live?airlineIata=VY&status=active
     * </pre>
     */
    @GetMapping("/live")
    public ResponseEntity<Object> liveSearch(
            @RequestParam(value = "flightIata",  required = false) String flightIata,
            @RequestParam(value = "depIata",     required = false) String depIata,
            @RequestParam(value = "arrIata",     required = false) String arrIata,
            @RequestParam(value = "airlineIata", required = false) String airlineIata,
            @RequestParam(value = "status",      required = false) String status) {

        // Validar que viene al menos un parámetro de búsqueda
        if (flightIata == null && depIata == null && airlineIata == null) {
            return ResponseEntity.badRequest().body(Map.of(
                "error", "Indica al menos uno de: flightIata, depIata (+arrIata opcional), airlineIata"
            ));
        }

        // Comprobar que la API key está configurada
        if (!externalFlightService.isConfigured()) {
            return ResponseEntity.status(503).body(Map.of(
                "error", "AviationStack no está configurado. Añade tu API key en application.yml",
                "path",  "skydelay.external-apis.aviation-stack.access-key",
                "info",  "Obtén una API key gratuita en https://aviationstack.com/signup/free"
            ));
        }

        List<LiveFlightDto> results;

        if (flightIata != null) {
            results = externalFlightService.searchByFlightIata(flightIata, status);
        } else if (depIata != null && arrIata != null) {
            results = externalFlightService.searchByRoute(depIata, arrIata, status);
        } else if (depIata != null) {
            results = externalFlightService.searchByRoute(depIata, "", status);
        } else {
            results = externalFlightService.searchByAirline(airlineIata, status);
        }

        return ResponseEntity.ok(results);
    }

    /**
     * Estado de la integración con AviationStack.
     * El frontend puede llamar a este endpoint al iniciar para mostrar u ocultar
     * la opción de búsqueda en tiempo real.
     *
     * <p>GET /api/flights/live/status
     */
    @GetMapping("/live/status")
    public Map<String, Object> liveStatus() {
        return Map.of(
            "configured", externalFlightService.isConfigured(),
            "provider",   "AviationStack",
            "docs",       "https://aviationstack.com/documentation#flights"
        );
    }
}
