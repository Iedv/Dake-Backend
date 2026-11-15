package com.example.demo.entity;
import lombok.Data;
import java.time.LocalDateTime;
@Data
public class ScoringExperiment {
    private String experimentId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private int score;
    private int rank;
}
