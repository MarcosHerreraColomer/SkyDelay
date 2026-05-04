package com.skydelay.service;

import com.skydelay.dto.TrainingProgressDto;
import com.skydelay.dto.TrainingResultDto;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Estado compartido del entrenamiento en curso. Es un singleton (un solo
 * entrenamiento simultáneo) que la {@link TrainingService} actualiza desde
 * el hilo trabajador y que el endpoint de progreso lee.
 */
@Component
public class TrainingProgressTracker {

    private final AtomicReference<TrainingProgressDto> state =
            new AtomicReference<>(TrainingProgressDto.idle());

    public TrainingProgressDto get() { return state.get(); }

    public boolean isRunning() {
        return "running".equals(state.get().state());
    }

    public void start() {
        state.set(new TrainingProgressDto(
                "running", 0.0, "loading", "Iniciando…",
                null, null, LocalDateTime.now()));
    }

    public void update(double progress, String stage, String message) {
        TrainingProgressDto cur = state.get();
        state.set(new TrainingProgressDto(
                "running", clamp(progress), stage, message,
                null, null, cur.startedAt()));
    }

    public void completed(TrainingResultDto result) {
        TrainingProgressDto cur = state.get();
        state.set(new TrainingProgressDto(
                "completed", 1.0, "done", "Entrenamiento completado",
                result, null, cur.startedAt()));
    }

    public void error(String message) {
        TrainingProgressDto cur = state.get();
        state.set(new TrainingProgressDto(
                "error", cur.progress(), cur.stage(), message,
                null, message, cur.startedAt()));
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }
}
