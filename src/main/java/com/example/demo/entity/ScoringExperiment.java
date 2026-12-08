package com.example.demo.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "scoring_experiments",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_scoring_student_experiment",
        columnNames = {"student_username", "experiment_id"}
    )
)
@Getter
@Setter
@NoArgsConstructor
public class ScoringExperiment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_username", nullable = false)
    private Student student;

    @Column(name = "experiment_id", length = 100, nullable = false)
    private String experimentId;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name = "score", nullable = false)
    private int score;

    /** rank 是 SQL 关键字，列名改用 rank_position。 */
    @Column(name = "rank_position", nullable = false)
    private int rank;
}
