package com.skydelay.dto.external;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Respuesta raíz de AviationStack GET /flights
 * Documentación: https://aviationstack.com/documentation#flights
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AviationStackResponse(
        @JsonProperty("pagination") Pagination pagination,
        @JsonProperty("data")       List<FlightData> data
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Pagination(
            @JsonProperty("limit")  int limit,
            @JsonProperty("offset") int offset,
            @JsonProperty("count")  int count,
            @JsonProperty("total")  int total
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FlightData(
            @JsonProperty("flight_date")   String flightDate,
            @JsonProperty("flight_status") String flightStatus,   // "scheduled", "active", "landed", "cancelled", "diverted", "unknown"
            @JsonProperty("departure")     Endpoint departure,
            @JsonProperty("arrival")       Endpoint arrival,
            @JsonProperty("airline")       AirlineInfo airline,
            @JsonProperty("flight")        FlightInfo flight,
            @JsonProperty("aircraft")      Aircraft aircraft,
            @JsonProperty("live")          Live live
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Endpoint(
            @JsonProperty("airport")          String airport,
            @JsonProperty("timezone")         String timezone,
            @JsonProperty("iata")             String iata,
            @JsonProperty("icao")             String icao,
            @JsonProperty("terminal")         String terminal,
            @JsonProperty("gate")             String gate,
            @JsonProperty("baggage")          String baggage,
            @JsonProperty("delay")            Integer delay,        // minutos de retraso (null si no hay)
            @JsonProperty("scheduled")        String scheduled,     // ISO 8601
            @JsonProperty("estimated")        String estimated,
            @JsonProperty("actual")           String actual,
            @JsonProperty("estimated_runway") String estimatedRunway,
            @JsonProperty("actual_runway")    String actualRunway
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AirlineInfo(
            @JsonProperty("name") String name,
            @JsonProperty("iata") String iata,
            @JsonProperty("icao") String icao
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FlightInfo(
            @JsonProperty("number")      String number,
            @JsonProperty("iata")        String iata,   // ej. "IB3456"
            @JsonProperty("icao")        String icao,
            @JsonProperty("codeshared")  CodeShared codeshared
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CodeShared(
            @JsonProperty("airline_name") String airlineName,
            @JsonProperty("airline_iata") String airlineIata,
            @JsonProperty("airline_icao") String airlineIcao,
            @JsonProperty("flight_number") String flightNumber,
            @JsonProperty("flight_iata")   String flightIata,
            @JsonProperty("flight_icao")   String flightIcao
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Aircraft(
            @JsonProperty("registration") String registration,
            @JsonProperty("iata")         String iata,
            @JsonProperty("icao")         String icao,
            @JsonProperty("icao24")       String icao24
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Live(
            @JsonProperty("updated")          String updated,
            @JsonProperty("latitude")         Double latitude,
            @JsonProperty("longitude")        Double longitude,
            @JsonProperty("altitude")         Double altitude,
            @JsonProperty("direction")        Double direction,
            @JsonProperty("speed_horizontal") Double speedHorizontal,
            @JsonProperty("speed_vertical")   Double speedVertical,
            @JsonProperty("is_ground")        Boolean isGround
    ) {}
}
