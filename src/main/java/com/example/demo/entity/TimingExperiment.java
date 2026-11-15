package com.example.demo.entity;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
@Data
public class TimingExperiment {
    private String experimentId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime hintClickTime;
    private int errorCount;
    private int duration;
    private Map<String, LocalDateTime> steps = new HashMap<>(); // 新增 steps 字段
}