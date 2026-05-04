package com.skydelay.model;

/**
 * Condición meteo agrupada estilo METAR. Mantenemos un set pequeño porque
 * cada valor se one-hot-encodea como feature.
 */
public enum WeatherCondition {
    CLEAR,
    CLOUDS,
    RAIN,
    SNOW,
    FOG,
    THUNDERSTORM
}
