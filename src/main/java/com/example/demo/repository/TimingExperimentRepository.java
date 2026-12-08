package com.example.demo.repository;

import com.example.demo.entity.TimingExperiment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TimingExperimentRepository extends JpaRepository<TimingExperiment, Long> {

    Optional<TimingExperiment> findTopByStudentUsernameAndExperimentIdOrderByAttemptDesc(
        String username,
        String experimentId
    );

    List<TimingExperiment> findByStudentUsernameOrderByExperimentIdAscAttemptAsc(String username);
}
