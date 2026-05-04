package com.skydelay.service;

import com.skydelay.config.SkyDelayProperties;
import com.skydelay.dto.LiveMetarDto;
import com.skydelay.dto.external.MetarResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Servicio que consulta la API pública de aviationweather.gov para obtener
 * datos METAR en tiempo real.
 *
 * <p>API gratuita — no requiere clave de autenticación.
 *
 * <p>Documentación: https://aviationweather.gov/api/documentation
 *
 * <p>Endpoint principal:
 * {@code GET https://aviationweather.gov/api/data/metar?ids=ICAO&format=json&hours=2}
 *
 * <p>El campo {@code ids} acepta:
 * <ul>
 *   <li>Un código ICAO de 4 letras (ej. "LEMD")</li>
 *   <li>Una lista separada por comas (ej. "LEMD,LEBL,LEPA")</li>
 *   <li>Un bounding box geográfico (ej. "37,-9,44,5")</li>
 * </ul>
 */
@Service
public class MetarService {

    private static final Logger log = LoggerFactory.getLogger(MetarService.class);

    private static final ParameterizedTypeReference<List<MetarResponse>> METAR_LIST =
            new ParameterizedTypeReference<>() {};

    private final WebClient webClient;
    private final int hoursBack;

    public MetarService(WebClient.Builder webClientBuilder,
                        SkyDelayProperties props) {
        var cfg = props.getExternalApis().getMetar();
        this.hoursBack = cfg.getHoursBack();
        this.webClient = webClientBuilder
                .baseUrl(cfg.getBaseUrl())
                .defaultHeader("Accept", "application/json")
                .build();
    }

    // -------------------------------------------------------------------------
    // Consulta METAR por código ICAO
    // -------------------------------------------------------------------------

    /**
     * Obtiene el METAR más reciente para un aeropuerto dado su código ICAO.
     *
     * @param icao código ICAO de 4 letras (ej. "LEMD" para Madrid-Barajas)
     * @return Optional con el METAR más reciente, o empty si no se encuentra
     */
    public Optional<LiveMetarDto> getMetarByIcao(String icao) {
        List<LiveMetarDto> all = getMetarListByIcao(List.of(icao));
        return all.stream().findFirst();
    }

    /**
     * Obtiene los METAR para múltiples aeropuertos en una sola llamada.
     *
     * @param icaoCodes lista de códigos ICAO (ej. ["LEMD", "LEBL", "LEPA"])
     * @return lista de DTOs METAR, vacía si no hay datos o error
     */
    public List<LiveMetarDto> getMetarListByIcao(List<String> icaoCodes) {
        if (icaoCodes == null || icaoCodes.isEmpty()) {
            return Collections.emptyList();
        }

        String ids = String.join(",", icaoCodes).toUpperCase();

        try {
            String uri = UriComponentsBuilder.newInstance()
                    .path("/metar")
                    .queryParam("ids", ids)
                    .queryParam("format", "json")
                    .queryParam("hours", hoursBack)
                    .build()
                    .toUriString();

            log.debug("aviationweather.gov GET {}", uri);

            List<MetarResponse> rawList = webClient.get()
                    .uri(uri)
                    .retrieve()
                    .bodyToMono(METAR_LIST)
                    .block();

            if (rawList == null || rawList.isEmpty()) {
                log.info("No se encontraron datos METAR para: {}", ids);
                return Collections.emptyList();
            }

            return rawList.stream()
                    .map(LiveMetarDto::from)
                    .toList();

        } catch (WebClientResponseException e) {
            log.error("Error HTTP al consultar METAR para {}: {} {}",
                    ids, e.getStatusCode(), e.getResponseBodyAsString());
            return Collections.emptyList();
        } catch (Exception e) {
            log.error("Error inesperado al consultar METAR para {}: {}", ids, e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    // -------------------------------------------------------------------------
    // Consulta METAR por bounding box geográfico
    // -------------------------------------------------------------------------

    /**
     * Obtiene todos los METAR de estaciones dentro de un bounding box.
     *
     * @param minLat latitud mínima
     * @param minLon longitud mínima
     * @param maxLat latitud máxima
     * @param maxLon longitud máxima
     */
    public List<LiveMetarDto> getMetarByBbox(double minLat, double minLon,
                                              double maxLat, double maxLon) {
        try {
            String bbox = String.format("%s,%s,%s,%s", minLat, minLon, maxLat, maxLon);

            String uri = UriComponentsBuilder.newInstance()
                    .path("/metar")
                    .queryParam("bbox", bbox)
                    .queryParam("format", "json")
                    .queryParam("hours", hoursBack)
                    .build()
                    .toUriString();

            log.debug("aviationweather.gov GET {}", uri);

            List<MetarResponse> rawList = webClient.get()
                    .uri(uri)
                    .retrieve()
                    .bodyToMono(METAR_LIST)
                    .block();

            if (rawList == null || rawList.isEmpty()) {
                return Collections.emptyList();
            }

            return rawList.stream()
                    .map(LiveMetarDto::from)
                    .toList();

        } catch (WebClientResponseException e) {
            log.error("Error HTTP al consultar METAR por bbox: {} {}",
                    e.getStatusCode(), e.getResponseBodyAsString());
            return Collections.emptyList();
        } catch (Exception e) {
            log.error("Error inesperado al consultar METAR por bbox: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    // -------------------------------------------------------------------------
    // Utilidad: IATA → ICAO (conversión para los principales aeropuertos)
    // -------------------------------------------------------------------------

    /**
     * Convierte código IATA a ICAO para los aeropuertos más comunes de España y Europa.
     * Si no se conoce la conversión, añade "LE" como prefijo (aeropuertos españoles).
     *
     * @param iata código IATA de 3 letras
     * @return código ICAO de 4 letras
     */
    public static String iataToIcao(String iata) {
        if (iata == null) return "";
        return switch (iata.toUpperCase()) {
            // España
            case "MAD" -> "LEMD";
            case "BCN" -> "LEBL";
            case "PMI" -> "LEPA";
            case "AGP" -> "LEMG";
            case "ALC" -> "LEAL";
            case "VLC" -> "LEVC";
            case "SVQ" -> "LEZL";
            case "BIO" -> "LEBB";
            case "SCQ" -> "LEST";
            case "VGO" -> "LEVX";
            case "OVD" -> "LEAS";
            case "LPA" -> "GCLP";
            case "TFN" -> "GCXO";
            case "TFS" -> "GCTS";
            case "ACE" -> "GCFV";
            case "FUE" -> "GCFV";
            case "IBZ" -> "LEIB";
            case "MAH" -> "LEMH";
            // Europa principal
            case "LHR" -> "EGLL";
            case "CDG" -> "LFPG";
            case "AMS" -> "EHAM";
            case "FRA" -> "EDDF";
            case "FCO" -> "LIRF";
            case "MXP" -> "LIMC";
            case "LIS" -> "LPPT";
            case "ORY" -> "LFPO";
            case "MUC" -> "EDDM";
            case "BRU" -> "EBBR";
            case "ZRH" -> "LSZH";
            case "VIE" -> "LOWW";
            case "CPH" -> "EKCH";
            case "ARN" -> "ESSA";
            case "OSL" -> "ENGM";
            case "HEL" -> "EFHK";
            // Fuera de Europa
            case "JFK" -> "KJFK";
            case "LAX" -> "KLAX";
            case "ORD" -> "KORD";
            case "DFW" -> "KDFW";
            case "MIA" -> "KMIA";
            case "DXB" -> "OMDB";
            case "SIN" -> "WSSS";
            case "HKG" -> "VHHH";
            case "NRT" -> "RJAA";
            case "GRU" -> "SBGR";
            // Fallback: aeropuertos españoles usan prefijo LE
            default -> {
                if (iata.length() == 3) {
                    yield "LE" + iata.toUpperCase();
                }
                yield iata.toUpperCase();
            }
        };
    }
}
