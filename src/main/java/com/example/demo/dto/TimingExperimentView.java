package com.example.demo.dto;

import java.time.LocalDateTime;
import java.util.Map;

public record TimingExperimentView(
    String experimentId,
    int attempt,
    LocalDateTime startTime,
    LocalDateTime endTime,
    LocalDateTime hintClickTime,
    int errorCount,
    int duration,
    Map<String, LocalDateTime> steps
) {
}
