package com.example.demo.dto;

import java.util.List;

public record StudentDetailResponse(
    String username,
    int loginDuration,
    List<TimingExperimentView> timingExperiments,
    List<ScoringExperimentView> scoringExperiments,
    List<QuizResultView> quizResults
) {
}
