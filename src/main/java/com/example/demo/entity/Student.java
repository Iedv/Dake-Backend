package com.example.demo.entity;
import lombok.Data;
import java.util.ArrayList;
import java.util.List;
@Data
public class Student {
    private String username;
    private String password;
    private int loginDuration;
    private List<TimingExperiment> timingExperiments;
    private List<ScoringExperiment> scoringExperiments;
    private List<QuizResult> quizResults;
}
