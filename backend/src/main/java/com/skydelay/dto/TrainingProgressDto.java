package com.skydelay.dto;

import java.time.LocalDateTime;

/**
 * Estado actual del entrenamiento. Se sirve por el endpoint de polling
 * para que el frontend pinte la barra de progreso.
 *
 * @param state    "idle" | "running" | "completed" | "error"
 * @param progress fracción [0,1]
 * @param stage    texto corto: "loading", "features-train", "training", "features-test", "metrics", "saving", "done"
 * @param message  detalle humano: "Epoch 120/400", "Extrayendo features (1234/4000)", ...
 * @param result   relleno cuando state="completed"
 * @param error    relleno cuando state="error"
 * @param startedAt cuándo arrancó este job (o null si idle)
 */
public record TrainingProgressDto(
        String state,
        double progress,
        String stage,
        String message,
        TrainingResultDto result,
        String error,
        LocalDateTime startedAt
) {
    public static TrainingProgressDto idle() {
        return new TrainingProgressDto("idle", 0, "idle", "Sin entrenamiento en curso", null, null, null);
    }
}
