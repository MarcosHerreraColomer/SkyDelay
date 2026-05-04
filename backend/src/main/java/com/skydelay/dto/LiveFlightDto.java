package com.skydelay.dto;

import com.skydelay.dto.external.AviationStackResponse.FlightData;

import java.util.Optional;

/**
 * DTO de vuelo en tiempo real devuelto al frontend.
 * Se construye a partir de la respuesta de AviationStack.
 */
public record LiveFlightDto(
        String flightIata,          // ej. "IB3456"
        String flightIcao,
        String flightNumber,
        String flightDate,
        String status,              // scheduled, active, landed, cancelled, diverted, unknown

        // Aerolínea
        String airlineName,
        String airlineIata,

        // Origen
        String departureAirport,
        String departureIata,
        String departureIcao,
        String departureScheduled,  // ISO 8601
        String departureEstimated,
        String departureActual,
        String departureTerminal,
        String departureGate,
        Integer departureDelay,     // minutos (null si no hay retraso)

        // Destino
        String arrivalAirport,
        String arrivalIata,
        String arrivalIcao,
        String arrivalScheduled,
        String arrivalEstimated,
        String arrivalActual,
        String arrivalTerminal,
        String arrivalGate,
        String arrivalBaggage,
        Integer arrivalDelay,

        // Aeronave (puede ser null en free tier)
        String aircraftRegistration,
        String aircraftIata,

        // Datos en vivo (solo si el vuelo está activo)
        Double liveLatitude,
        Double liveLongitude,
        Double liveAltitude,
        Double liveDirection,
        Double liveSpeedKts,
        Boolean liveIsGround
) {
    /**
     * Factory estático que construye el DTO a partir de la respuesta de AviationStack.
     */
    public static LiveFlightDto from(FlightData d) {
        var dep = d.departure();
        var arr = d.arrival();
        var al  = d.airline();
        var fl  = d.flight();
        var ac  = d.aircraft();
        var lv  = d.live();

        return new LiveFlightDto(
                fl != null ? fl.iata()   : null,
                fl != null ? fl.icao()   : null,
                fl != null ? fl.number() : null,
                d.flightDate(),
                d.flightStatus(),

                al  != null ? al.name() : null,
                al  != null ? al.iata() : null,

                dep != null ? dep.airport()   : null,
                dep != null ? dep.iata()      : null,
                dep != null ? dep.icao()      : null,
                dep != null ? dep.scheduled() : null,
                dep != null ? dep.estimated() : null,
                dep != null ? dep.actual()    : null,
                dep != null ? dep.terminal()  : null,
                dep != null ? dep.gate()      : null,
                dep != null ? dep.delay()     : null,

                arr != null ? arr.airport()   : null,
                arr != null ? arr.iata()      : null,
                arr != null ? arr.icao()      : null,
                arr != null ? arr.scheduled() : null,
                arr != null ? arr.estimated() : null,
                arr != null ? arr.actual()    : null,
                arr != null ? arr.terminal()  : null,
                arr != null ? arr.gate()      : null,
                arr != null ? arr.baggage()   : null,
                arr != null ? arr.delay()     : null,

                ac != null ? ac.registration() : null,
                ac != null ? ac.iata()         : null,

                lv != null ? lv.latitude()        : null,
                lv != null ? lv.longitude()       : null,
                lv != null ? lv.altitude()        : null,
                lv != null ? lv.direction()       : null,
                lv != null ? lv.speedHorizontal() : null,
                lv != null ? lv.isGround()        : null
        );
    }
}
