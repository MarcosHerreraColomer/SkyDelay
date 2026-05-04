package com.skydelay.dto;

import com.skydelay.model.Airport;

public record AirportDto(String iata, String icao, String name, String city, String country,
                         double latitude, double longitude) {
    public static AirportDto from(Airport a) {
        return new AirportDto(a.getIata(), a.getIcao(), a.getName(),
                a.getCity(), a.getCountry(), a.getLatitude(), a.getLongitude());
    }
}
