package com.skydelay.dto.external;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Respuesta de la API pública de aviationweather.gov para datos METAR.
 * Endpoint: GET https://aviationweather.gov/api/data/metar?ids=LEMD&format=json
 * Documentación: https://aviationweather.gov/api/documentation
 *
 * Cada elemento del array JSON devuelto se mapea a este record.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MetarResponse(
        /** Identificador ICAO de la estación, ej. "LEMD" */
        @JsonProperty("icaoId")       String icaoId,
        /** Identificador IATA de la estación, ej. "MAD" */
        @JsonProperty("iataId")       String iataId,
        /** Nombre del aeropuerto */
        @JsonProperty("name")         String name,
        /** Texto METAR completo en formato raw */
        @JsonProperty("rawOb")        String rawOb,
        /** Temperatura en °C */
        @JsonProperty("temp")         Double temp,
        /** Punto de rocío en °C */
        @JsonProperty("dewp")         Double dewp,
        /** Viento: dirección en grados */
        @JsonProperty("wdir")         Object wdir,          // puede ser Integer o "VRB"
        /** Viento: velocidad en nudos */
        @JsonProperty("wspd")         Integer wspd,
        /** Viento: ráfagas en nudos */
        @JsonProperty("wgst")         Integer wgst,
        /** Visibilidad en millas terrestres */
        @JsonProperty("visib")        Object visib,         // puede ser "10+" o un Double
        /** Altímetro en pulgadas Hg */
        @JsonProperty("altim")        Double altim,
        /** Nubosidad: descripción del cielo */
        @JsonProperty("cover")        String cover,
        /** Condiciones meteorológicas presentes (lluvia, niebla, etc.) */
        @JsonProperty("wx")           String wx,
        /** Tiempo de observación UTC (epoch seconds) */
        @JsonProperty("obsTime")      Long obsTime,
        /** Tipo de reporte: "METAR" o "SPECI" */
        @JsonProperty("reportType")   String reportType,
        /** Techo de nubes en pies */
        @JsonProperty("cldBas1")      Integer cldBas1,
        /** Cobertura de nubes capa 1 */
        @JsonProperty("cldCvg1")      String cldCvg1,
        /** Techo de nubes capa 2 en pies */
        @JsonProperty("cldBas2")      Integer cldBas2,
        /** Cobertura de nubes capa 2 */
        @JsonProperty("cldCvg2")      String cldCvg2,
        /** Techo de nubes capa 3 en pies */
        @JsonProperty("cldBas3")      Integer cldBas3,
        /** Cobertura de nubes capa 3 */
        @JsonProperty("cldCvg3")      String cldCvg3,
        /** Elevación de la estación en metros */
        @JsonProperty("elev")         Double elev,
        /** Latitud */
        @JsonProperty("lat")          Double lat,
        /** Longitud */
        @JsonProperty("lon")          Double lon
) {}
