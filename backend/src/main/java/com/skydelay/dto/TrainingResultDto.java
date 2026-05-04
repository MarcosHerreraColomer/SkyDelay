package com.skydelay.dto;

import java.time.LocalDateTime;

public record TrainingResultDto(
        Long modelVersionId,
        int version,
        int trainingSamples,
        double accuracy,
        double auc,
        double brierScore,
        boolean active,
        LocalDateTime trainedAt
) { }
