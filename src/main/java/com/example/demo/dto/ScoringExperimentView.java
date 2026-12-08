package com.example.demo.dto;

import java.time.LocalDateTime;

public record ScoringExperimentView(
    String experimentId,
    LocalDateTime startTime,
    LocalDateTime endTime,
    int score,
    int rank
) {
}
