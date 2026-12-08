package com.example.demo.repository;

import com.example.demo.entity.ScoringExperiment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ScoringExperimentRepository extends JpaRepository<ScoringExperiment, Long> {

    Optional<ScoringExperiment> findByStudentUsernameAndExperimentId(String username, String experimentId);

    List<ScoringExperiment> findByExperimentIdOrderByScoreDesc(String experimentId);
}
