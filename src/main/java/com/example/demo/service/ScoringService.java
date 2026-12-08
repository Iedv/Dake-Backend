package com.example.demo.service;

import com.example.demo.dto.ScoringSubmitRequest;
import com.example.demo.entity.ScoringExperiment;
import com.example.demo.entity.Student;
import com.example.demo.exception.BusinessException;
import com.example.demo.repository.ScoringExperimentRepository;
import com.example.demo.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class ScoringService {

    private final StudentRepository studentRepository;
    private final ScoringExperimentRepository scoringExperimentRepository;
    private final TransactionTemplate transactionTemplate;

    /**
     * 同一实验的排名计算必须串行，否则并发提交时两个事务可能都看不到对方，
     * 从而都把自己算成第 1 名。锁在事务提交后才释放。
     */
    private final ConcurrentHashMap<String, Object> rankLocks = new ConcurrentHashMap<>();

    public int submitScore(ScoringSubmitRequest request) {
        Object lock = rankLocks.computeIfAbsent(request.experimentId(), key -> new Object());
        synchronized (lock) {
            Integer rank = transactionTemplate.execute(status -> doSubmitScore(request));
            return rank == null ? 1 : rank;
        }
    }

    private int doSubmitScore(ScoringSubmitRequest request) {
        Student student = studentRepository.findByIdForUpdate(request.username())
            .orElseThrow(() -> new BusinessException("用户不存在"));

        if (student.getScoringExperiments() == null) {
            student.setScoringExperiments(new ArrayList<>());
        }

        ScoringExperiment experiment = scoringExperimentRepository
            .findByStudentUsernameAndExperimentId(request.username(), request.experimentId())
            .orElseGet(() -> {
                ScoringExperiment created = new ScoringExperiment();
                created.setStudent(student);
                created.setExperimentId(request.experimentId());
                student.getScoringExperiments().add(created);
                return created;
            });

        experiment.setScore(request.score());
        scoringExperimentRepository.saveAndFlush(experiment);

        List<ScoringExperiment> all = scoringExperimentRepository
            .findByExperimentIdOrderByScoreDesc(request.experimentId());

        int rank = 0;
        int lastScore = Integer.MIN_VALUE;
        for (int i = 0; i < all.size(); i++) {
            ScoringExperiment current = all.get(i);
            if (current.getScore() != lastScore) {
                rank = i + 1;
                lastScore = current.getScore();
            }
            current.setRank(rank);
        }
        scoringExperimentRepository.flush();

        return experiment.getRank();
    }
}
