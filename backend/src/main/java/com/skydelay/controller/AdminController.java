package com.skydelay.controller;

import com.skydelay.dto.TrainingProgressDto;
import com.skydelay.dto.TrainingResultDto;
import com.skydelay.service.TrainingService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final TrainingService training;

    public AdminController(TrainingService training) {
        this.training = training;
    }

    /** Lanza el entrenamiento en background y devuelve el progreso inicial. */
    @PostMapping("/train")
    public TrainingProgressDto train() {
        return training.startTraining();
    }

    /** Endpoint de polling: estado actual del entrenamiento (idle/running/completed/error). */
    @GetMapping("/train/progress")
    public TrainingProgressDto progress() {
        return training.getProgress();
    }

    @GetMapping("/models")
    public List<TrainingResultDto> models() {
        return training.listVersions();
    }

    @PostMapping("/models/{id}/activate")
    public void activate(@PathVariable Long id) {
        training.activate(id);
    }
}
