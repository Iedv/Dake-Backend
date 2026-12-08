package com.example.demo.dto;

public record StudentSummaryResponse(
    String username,
    int loginDuration,
    int timingExperimentCount,
    int scoringExperimentCount,
    int quizCount,
    int correctQuizCount,
    int totalErrors,
    Double averageScore
) {
}
