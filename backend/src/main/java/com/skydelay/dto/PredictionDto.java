package com.skydelay.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Predicción tal y como la consume el frontend.
 *
 * @param probability  probabilidad de retraso ≥ 15 min, [0,1]
 * @param riskLabel    "low" (<0.25), "medium" (<0.55), "high" en caso contrario
 * @param explanation  contribuciones por feature, ordenadas por |contribución| desc
 * @param modelVersion versión del modelo que produjo esta predicción
 */
public record PredictionDto(
        double probability,
        String riskLabel,
        List<Contribution> explanation,
        int modelVersion,
        LocalDateTime computedAt
) {
    public record Contribution(String feature, double value, double weight, double contribution) { }
}
