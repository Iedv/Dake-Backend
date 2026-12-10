package com.example.demo.service;

import com.example.demo.dto.ExperimentTimeRequest;
import com.example.demo.entity.ScoringExperiment;
import com.example.demo.entity.Student;
import com.example.demo.entity.TimingExperiment;
import com.example.demo.exception.BusinessException;
import com.example.demo.repository.StudentRepository;
import com.example.demo.repository.TimingExperimentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;

@Service
@RequiredArgsConstructor
public class ExperimentService {

    public static final String EXPERIMENT_TWO = "检测端口扫描攻击";
    public static final String EXPERIMENT_TWO_STEP = "tcp S";

    private final StudentRepository studentRepository;
    private final TimingExperimentRepository timingExperimentRepository;
    private final MonitorService monitorService;

    @Transactional
    public String recordExperimentTime(ExperimentTimeRequest request) {
        Student student = studentRepository.findByIdForUpdate(request.username())
            .orElseThrow(() -> new BusinessException("学生不存在"));

        if (EXPERIMENT_TWO.equals(request.experimentId())) {
            return recordExperimentTwoTime(student, request.experimentType(), request.timeType());
        }

        switch (request.experimentType()) {
            case "timing" -> recordTimingTime(student, request.experimentId(), request.timeType());
            case "scoring" -> recordScoringTime(student, request.experimentId(), request.timeType());
            default -> throw new BusinessException("实验类型无效");
        }
        return null;
    }

    @Transactional
    public void incrementErrorCount(String username, String experimentId) {
        studentRepository.findByIdForUpdate(username)
            .orElseThrow(() -> new BusinessException("用户不存在"));

        TimingExperiment experiment = latestTiming(username, experimentId);
        if (EXPERIMENT_TWO.equals(experimentId)) {
            ensureActiveExperimentTwo(experiment);
            if (!hasExperimentTwoDetection(experiment)) {
                throw new BusinessException("请先完成并保存一次有效检测，再提交答案");
            }
        }
        experiment.setErrorCount(experiment.getErrorCount() + 1);
        // 实时监控：记录一次错误警报（内存态，不影响数据库写入）
        monitorService.recordError(experimentId);
    }

    @Transactional
    public void recordStepTime(String username, String experimentId, String stepName) {
        studentRepository.findByIdForUpdate(username)
            .orElseThrow(() -> new BusinessException("用户不存在"));

        TimingExperiment experiment = latestTiming(username, experimentId);
        if (EXPERIMENT_TWO.equals(experimentId)) {
            ensureActiveExperimentTwo(experiment);
            if (!EXPERIMENT_TWO_STEP.equals(stepName)) {
                throw new BusinessException("实验二的检测步骤无效");
            }
        }
        if (experiment.getSteps() == null) {
            experiment.setSteps(new HashMap<>());
        }
        experiment.getSteps().putIfAbsent(stepName, LocalDateTime.now());
    }

    private TimingExperiment latestTiming(String username, String experimentId) {
        return timingExperimentRepository
            .findTopByStudentUsernameAndExperimentIdOrderByAttemptDesc(username, experimentId)
            .orElseThrow(() -> new BusinessException("实验ID不存在"));
    }

    private String recordExperimentTwoTime(Student student, String experimentType, String timeType) {
        if (!"timing".equals(experimentType)) {
            throw new BusinessException("实验二只接受计时实验记录");
        }
        if (!"startTime".equals(timeType) && !"endTime".equals(timeType) && !"hintClickTime".equals(timeType)) {
            throw new BusinessException("实验二的时间类型无效");
        }

        TimingExperiment experiment = timingExperimentRepository
            .findTopByStudentUsernameAndExperimentIdOrderByAttemptDesc(student.getUsername(), EXPERIMENT_TWO)
            .orElse(null);

        if ("startTime".equals(timeType)) {
            if (experiment != null && experiment.getEndTime() != null
                && (experiment.getStartTime() == null || !hasExperimentTwoDetection(experiment))) {
                throw new BusinessException("已有实验二记录不完整，请联系管理员核对");
            }
            if (experiment == null) {
                experiment = new TimingExperiment();
                experiment.setStudent(student);
                experiment.setExperimentId(EXPERIMENT_TWO);
                experiment.setAttempt(1);
                experiment.setStartTime(LocalDateTime.now());
                timingExperimentRepository.save(experiment);
            } else if (experiment.getStartTime() == null) {
                experiment.setStartTime(LocalDateTime.now());
            }
            return experimentTwoState(experiment);
        }

        if (experiment == null || experiment.getStartTime() == null) {
            throw new BusinessException("请先开始实验二");
        }

        if ("endTime".equals(timeType)) {
            if (!hasExperimentTwoDetection(experiment)) {
                throw new BusinessException("请先完成并保存一次有效检测");
            }
            if (experiment.getEndTime() == null) {
                LocalDateTime now = LocalDateTime.now();
                experiment.setEndTime(now);
                experiment.setDuration((int) Duration.between(experiment.getStartTime(), now).getSeconds());
            }
            return experimentTwoState(experiment);
        }

        // hintClickTime
        ensureActiveExperimentTwo(experiment);
        if (experiment.getHintClickTime() == null) {
            experiment.setHintClickTime(LocalDateTime.now());
        }
        return experimentTwoState(experiment);
    }

    private boolean hasExperimentTwoDetection(TimingExperiment experiment) {
        return experiment.getSteps() != null && experiment.getSteps().get(EXPERIMENT_TWO_STEP) != null;
    }

    private void ensureActiveExperimentTwo(TimingExperiment experiment) {
        if (experiment == null || experiment.getStartTime() == null) {
            throw new BusinessException("请先开始实验二");
        }
        if (experiment.getEndTime() != null) {
            throw new BusinessException("实验二已完成，不能修改完成记录");
        }
    }

    private String experimentTwoState(TimingExperiment experiment) {
        if (experiment.getEndTime() != null) {
            return "completed";
        }
        return hasExperimentTwoDetection(experiment) ? "detected" : "started";
    }

    private void recordTimingTime(Student student, String experimentId, String timeType) {
        TimingExperiment experiment = timingExperimentRepository
            .findTopByStudentUsernameAndExperimentIdOrderByAttemptDesc(student.getUsername(), experimentId)
            .orElse(null);
        LocalDateTime now = LocalDateTime.now();

        // 已经点过“开始”的实验再次开始，视为新的一次尝试
        if ("startTime".equals(timeType) && experiment != null && experiment.getStartTime() != null) {
            TimingExperiment nextAttempt = new TimingExperiment();
            nextAttempt.setStudent(student);
            nextAttempt.setExperimentId(experimentId);
            nextAttempt.setAttempt(experiment.getAttempt() + 1);
            nextAttempt.setStartTime(now);
            timingExperimentRepository.save(nextAttempt);
            return;
        }

        if (experiment == null) {
            experiment = new TimingExperiment();
            experiment.setStudent(student);
            experiment.setExperimentId(experimentId);
            experiment.setAttempt(1);
            timingExperimentRepository.save(experiment);
        }

        switch (timeType) {
            case "startTime" -> experiment.setStartTime(now);
            case "endTime" -> {
                if (experiment.getEndTime() == null) {
                    experiment.setEndTime(now);
                    if (experiment.getStartTime() != null) {
                        experiment.setDuration(
                            (int) Duration.between(experiment.getStartTime(), now).getSeconds()
                        );
                    }
                }
            }
            case "hintClickTime" -> {
                if (experiment.getHintClickTime() == null) {
                    experiment.setHintClickTime(now);
                }
            }
            default -> throw new BusinessException("无效的时间类型: " + timeType);
        }
    }

    private void recordScoringTime(Student student, String experimentId, String timeType) {
        ScoringExperiment experiment = student.getScoringExperiments().stream()
            .filter(item -> experimentId.equals(item.getExperimentId()))
            .findFirst()
            .orElseGet(() -> {
                ScoringExperiment created = new ScoringExperiment();
                created.setExperimentId(experimentId);
                created.setStudent(student);
                student.getScoringExperiments().add(created);
                return created;
            });

        LocalDateTime now = LocalDateTime.now();
        switch (timeType) {
            case "startTime" -> {
                if (experiment.getStartTime() == null) {
                    experiment.setStartTime(now);
                }
            }
            case "endTime" -> {
                if (experiment.getEndTime() == null) {
                    experiment.setEndTime(now);
                }
            }
            default -> throw new BusinessException("无效的时间类型: " + timeType);
        }
    }
}
