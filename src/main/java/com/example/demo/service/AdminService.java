package com.example.demo.service;

import com.example.demo.dto.QuizResultView;
import com.example.demo.dto.ScoringExperimentView;
import com.example.demo.dto.StudentDetailResponse;
import com.example.demo.dto.StudentSummaryResponse;
import com.example.demo.dto.TimingExperimentView;
import com.example.demo.entity.QuizResult;
import com.example.demo.entity.ScoringExperiment;
import com.example.demo.entity.Student;
import com.example.demo.entity.TimingExperiment;
import com.example.demo.exception.BusinessException;
import com.example.demo.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final StudentRepository studentRepository;

    @Transactional(readOnly = true)
    public List<StudentSummaryResponse> listStudents() {
        return studentRepository.findAll(Sort.by(Sort.Direction.ASC, "username")).stream()
            .map(this::toSummary)
            .toList();
    }

    @Transactional(readOnly = true)
    public StudentDetailResponse getStudent(String username) {
        Student student = studentRepository.findById(username)
            .orElseThrow(() -> new BusinessException("用户不存在"));
        return toDetail(student);
    }

    private StudentSummaryResponse toSummary(Student student) {
        List<TimingExperiment> timings = safe(student.getTimingExperiments());
        List<ScoringExperiment> scorings = safe(student.getScoringExperiments());
        List<QuizResult> quizzes = safe(student.getQuizResults());

        int correctQuizCount = (int) quizzes.stream().filter(QuizResult::isCorrect).count();
        int totalErrors = timings.stream().mapToInt(TimingExperiment::getErrorCount).sum();
        Double averageScore = scorings.isEmpty()
            ? null
            : scorings.stream().mapToInt(ScoringExperiment::getScore).average().orElse(0);

        return new StudentSummaryResponse(
            student.getUsername(),
            student.getLoginDuration(),
            timings.size(),
            scorings.size(),
            quizzes.size(),
            correctQuizCount,
            totalErrors,
            averageScore
        );
    }

    private StudentDetailResponse toDetail(Student student) {
        List<TimingExperimentView> timings = safe(student.getTimingExperiments()).stream()
            .sorted(Comparator.comparing(TimingExperiment::getExperimentId)
                .thenComparingInt(TimingExperiment::getAttempt))
            .map(experiment -> new TimingExperimentView(
                experiment.getExperimentId(),
                experiment.getAttempt(),
                experiment.getStartTime(),
                experiment.getEndTime(),
                experiment.getHintClickTime(),
                experiment.getErrorCount(),
                experiment.getDuration(),
                experiment.getSteps() == null
                    ? Map.of()
                    : new LinkedHashMap<>(experiment.getSteps())
            ))
            .toList();

        List<ScoringExperimentView> scorings = safe(student.getScoringExperiments()).stream()
            .sorted(Comparator.comparing(ScoringExperiment::getExperimentId))
            .map(experiment -> new ScoringExperimentView(
                experiment.getExperimentId(),
                experiment.getStartTime(),
                experiment.getEndTime(),
                experiment.getScore(),
                experiment.getRank()
            ))
            .toList();

        List<QuizResultView> quizzes = safe(student.getQuizResults()).stream()
            .sorted(Comparator.comparingInt(QuizResult::getQuestionId))
            .map(result -> new QuizResultView(result.getQuestionId(), result.isCorrect()))
            .toList();

        return new StudentDetailResponse(
            student.getUsername(),
            student.getLoginDuration(),
            timings,
            scorings,
            quizzes
        );
    }

    private <T> List<T> safe(List<T> list) {
        return list == null ? List.of() : list;
    }
}
