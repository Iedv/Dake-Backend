package com.example.demo.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Entity
@Table(
    name = "timing_experiments",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_timing_student_experiment_attempt",
        columnNames = {"student_username", "experiment_id", "attempt"}
    )
)
@Getter
@Setter
@NoArgsConstructor
public class TimingExperiment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_username", nullable = false)
    private Student student;

    @Column(name = "experiment_id", length = 100, nullable = false)
    private String experimentId;

    /**
     * 同一实验的第几次尝试，从 1 开始。
     * columnDefinition 带默认值，兼容从阶段 2 的旧表升级（旧行自动填 1）。
     */
    @Column(name = "attempt", nullable = false, columnDefinition = "integer default 1")
    private int attempt = 1;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name = "hint_click_time")
    private LocalDateTime hintClickTime;

    @Column(name = "error_count", nullable = false)
    private int errorCount;

    @Column(name = "duration", nullable = false)
    private int duration;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
        name = "timing_experiment_steps",
        joinColumns = @JoinColumn(name = "timing_experiment_id"),
        uniqueConstraints = @UniqueConstraint(
            name = "uk_timing_step_name",
            columnNames = {"timing_experiment_id", "step_name"}
        )
    )
    @MapKeyColumn(name = "step_name", length = 100)
    @Column(name = "recorded_at", nullable = false)
    private Map<String, LocalDateTime> steps = new HashMap<>();

    @PrePersist
    void ensureAttempt() {
        if (attempt <= 0) {
            attempt = 1;
        }
    }
}
