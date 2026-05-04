package com.skydelay.service;

import com.skydelay.config.SkyDelayProperties;
import com.skydelay.dto.LiveFlightDto;
import com.skydelay.dto.external.AviationStackResponse;
import com.skydelay.dto.external.AviationStackResponse.FlightData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Collections;
import java.util.List;

/**
 * Servicio que consulta la API de AviationStack para obtener vuelos reales
 * en tiempo real o históricos recientes.
 *
 * <p>Documentación oficial: https://aviationstack.com/documentation#flights
 *
 * <p>Parámetros clave:
 * <ul>
 *   <li>{@code flight_iata}  – número de vuelo IATA (ej. "IB3456")</li>
 *   <li>{@code flight_icao}  – número de vuelo ICAO (ej. "IBE3456")</li>
 *   <li>{@code dep_iata}     – IATA del aeropuerto de origen</li>
 *   <li>{@code arr_iata}     – IATA del aeropuerto de destino</li>
 *   <li>{@code airline_iata} – IATA de la aerolínea</li>
 *   <li>{@code flight_status}– estado (scheduled, active, landed, cancelled)</li>
 *   <li>{@code flight_date}  – fecha (yyyy-MM-dd); el plan gratuito sólo devuelve datos del día actual</li>
 * </ul>
 */
@Service
public class ExternalFlightService {

    private static final Logger log = LoggerFactory.getLogger(ExternalFlightService.class);

    private final WebClient webClient;
    private final SkyDelayProperties.ExternalApis.AviationStack config;

    public ExternalFlightService(WebClient.Builder webClientBuilder,
                                 SkyDelayProperties props) {
        this.config = props.getExternalApis().getAviationStack();
        this.webClient = webClientBuilder
                .baseUrl(config.getBaseUrl())
                .build();
    }

    // -------------------------------------------------------------------------
    // Búsqueda por número de vuelo IATA (ej. "IB3456" o "IB 3456")
    // -------------------------------------------------------------------------

    /**
     * Busca vuelos por número IATA, opcionalmente filtrando por estado.
     *
     * @param flightIata número IATA del vuelo (ej. "IB3456")
     * @param status     filtro opcional de estado (null = todos)
     */
    public List<LiveFlightDto> searchByFlightIata(String flightIata, String status) {
        if (config.getAccessKey().isBlank()) {
            log.warn("AviationStack access-key no configurada. Configúrala en application.yml → skydelay.external-apis.aviation-stack.access-key");
            return Collections.emptyList();
        }

        try {
            var uriBuilder = UriComponentsBuilder.newInstance()
                    .path("/flights")
                    .queryParam("access_key", config.getAccessKey())
                    .queryParam("flight_iata", flightIata.replace(" ", "").toUpperCase())
                    .queryParam("limit", config.getLimit());

            if (status != null && !status.isBlank()) {
                uriBuilder.queryParam("flight_status", status.toLowerCase());
            }

            String uri = uriBuilder.build().toUriString();
            log.debug("AviationStack GET {}", uri);

            AviationStackResponse response = webClient.get()
                    .uri(uri)
                    .retrieve()
                    .bodyToMono(AviationStackResponse.class)
                    .block();

            if (response == null || response.data() == null) {
                return Collections.emptyList();
            }

            return response.data().stream()
                    .map(LiveFlightDto::from)
                    .toList();

        } catch (WebClientResponseException e) {
            log.error("Error HTTP llamando a AviationStack: {} {}", e.getStatusCode(), e.getResponseBodyAsString());
            return Collections.emptyList();
        } catch (Exception e) {
            log.error("Error inesperado llamando a AviationStack: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    // -------------------------------------------------------------------------
    // Búsqueda por ruta (origen → destino)
    // -------------------------------------------------------------------------

    /**
     * Busca vuelos entre dos aeropuertos.
     *
     * @param depIata IATA del aeropuerto de salida (ej. "MAD")
     * @param arrIata IATA del aeropuerto de llegada (ej. "BCN")
     * @param status  filtro opcional de estado
     */
    public List<LiveFlightDto> searchByRoute(String depIata, String arrIata, String status) {
        if (config.getAccessKey().isBlank()) {
            log.warn("AviationStack access-key no configurada.");
            return Collections.emptyList();
        }

        try {
            var uriBuilder = UriComponentsBuilder.newInstance()
                    .path("/flights")
                    .queryParam("access_key", config.getAccessKey())
                    .queryParam("dep_iata", depIata.toUpperCase())
                    .queryParam("arr_iata", arrIata.toUpperCase())
                    .queryParam("limit", config.getLimit());

            if (status != null && !status.isBlank()) {
                uriBuilder.queryParam("flight_status", status.toLowerCase());
            }

            String uri = uriBuilder.build().toUriString();
            log.debug("AviationStack GET {}", uri);

            AviationStackResponse response = webClient.get()
                    .uri(uri)
                    .retrieve()
                    .bodyToMono(AviationStackResponse.class)
                    .block();

            if (response == null || response.data() == null) {
                return Collections.emptyList();
            }

            return response.data().stream()
                    .map(LiveFlightDto::from)
                    .toList();

        } catch (WebClientResponseException e) {
            log.error("Error HTTP llamando a AviationStack: {} {}", e.getStatusCode(), e.getResponseBodyAsString());
            return Collections.emptyList();
        } catch (Exception e) {
            log.error("Error inesperado llamando a AviationStack: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    // -------------------------------------------------------------------------
    // Búsqueda por aerolínea y estado
    // -------------------------------------------------------------------------

    /**
     * Obtiene vuelos activos de una aerolínea.
     *
     * @param airlineIata código IATA de la aerolínea (ej. "IB")
     * @param status      filtro de estado (ej. "active", "scheduled")
     */
    public List<LiveFlightDto> searchByAirline(String airlineIata, String status) {
        if (config.getAccessKey().isBlank()) {
            log.warn("AviationStack access-key no configurada.");
            return Collections.emptyList();
        }

        try {
            var uriBuilder = UriComponentsBuilder.newInstance()
                    .path("/flights")
                    .queryParam("access_key", config.getAccessKey())
                    .queryParam("airline_iata", airlineIata.toUpperCase())
                    .queryParam("limit", config.getLimit());

            if (status != null && !status.isBlank()) {
                uriBuilder.queryParam("flight_status", status.toLowerCase());
            }

            String uri = uriBuilder.build().toUriString();
            log.debug("AviationStack GET {}", uri);

            AviationStackResponse response = webClient.get()
                    .uri(uri)
                    .retrieve()
                    .bodyToMono(AviationStackResponse.class)
                    .block();

            if (response == null || response.data() == null) {
                return Collections.emptyList();
            }

            return response.data().stream()
                    .map(LiveFlightDto::from)
                    .toList();

        } catch (WebClientResponseException e) {
            log.error("Error HTTP llamando a AviationStack: {} {}", e.getStatusCode(), e.getResponseBodyAsString());
            return Collections.emptyList();
        } catch (Exception e) {
            log.error("Error inesperado llamando a AviationStack: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    // -------------------------------------------------------------------------
    // Helper: ¿está configurada la API key?
    // -------------------------------------------------------------------------

    public boolean isConfigured() {
        return config.getAccessKey() != null && !config.getAccessKey().isBlank()
                && !config.getAccessKey().equals("TU_API_KEY_AQUI");
    }
}
