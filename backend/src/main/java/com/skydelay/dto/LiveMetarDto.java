package com.skydelay.dto;

import com.skydelay.dto.external.MetarResponse;

import java.time.Instant;

/**
 * DTO de datos METAR en tiempo real devuelto al frontend.
 * Se construye a partir de la respuesta de aviationweather.gov.
 */
public record LiveMetarDto(
        String icaoId,
        String iataId,
        String stationName,

        /** Texto METAR completo (raw) */
        String rawMetar,

        /** Fecha/hora de la observación en UTC (ISO 8601) */
        String observationTime,

        Double tempCelsius,
        Double dewpointCelsius,

        /** Dirección del viento en grados (puede ser "VRB") */
        String windDirection,
        Integer windSpeedKts,
        Integer windGustKts,

        /** Visibilidad (puede ser "10+" millas o un número) */
        String visibilityMiles,

        /** Altímetro en inHg */
        Double altimeterInHg,
        /** Altímetro convertido a hPa (QNH) */
        Double qnhHpa,

        /** Descripción de cobertura de nubes general */
        String skyCover,
        /** Condiciones presentes: lluvia, niebla, etc. */
        String presentWeather,

        /** Capa 1: cobertura y techo en pies */
        String cloudLayer1Coverage,
        Integer cloudLayer1BaseFt,
        String cloudLayer2Coverage,
        Integer cloudLayer2BaseFt,
        String cloudLayer3Coverage,
        Integer cloudLayer3BaseFt,

        Double latitude,
        Double longitude,
        Double elevationM
) {
    public static LiveMetarDto from(MetarResponse r) {
        // Convertir altímetro de inHg a hPa
        Double qnh = r.altim() != null ? Math.round(r.altim() * 33.8639 * 10.0) / 10.0 : null;

        // Convertir epoch a ISO 8601
        String obsTime = r.obsTime() != null
                ? Instant.ofEpochSecond(r.obsTime()).toString()
                : null;

        return new LiveMetarDto(
                r.icaoId(),
                r.iataId(),
                r.name(),
                r.rawOb(),
                obsTime,
                r.temp(),
                r.dewp(),
                r.wdir()  != null ? r.wdir().toString()  : null,
                r.wspd(),
                r.wgst(),
                r.visib() != null ? r.visib().toString() : null,
                r.altim(),
                qnh,
                r.cover(),
                r.wx(),
                r.cldCvg1(), r.cldBas1(),
                r.cldCvg2(), r.cldBas2(),
                r.cldCvg3(), r.cldBas3(),
                r.lat(),
                r.lon(),
                r.elev()
        );
    }
}
