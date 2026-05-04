package com.skydelay.dto;

/** Lo que devuelve {@code GET /api/flights/{id}}: vuelo + última predicción. */
public record FlightDetailDto(FlightDto flight, PredictionDto prediction) { }
