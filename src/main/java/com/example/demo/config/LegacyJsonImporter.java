package com.example.demo.config;

import com.example.demo.entity.QuizResult;
import com.example.demo.entity.ScoringExperiment;
import com.example.demo.entity.Student;
import com.example.demo.entity.TimingExperiment;
import com.example.demo.repository.StudentRepository;
import com.example.demo.service.PasswordService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.import-legacy-json", havingValue = "true")
public class LegacyJsonImporter implements ApplicationRunner {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[\\p{L}\\p{N}_-]{1,32}$");

    private final AppProperties appProperties;
    private final StudentRepository studentRepository;
    private final PasswordService passwordService;
    private final ObjectMapper objectMapper;

    @Override
    public void run(ApplicationArguments args) {
        Path dataDir = Path.of(appProperties.getDataDir()).toAbsolutePath().normalize();
        if (!Files.isDirectory(dataDir)) {
            log.warn("Legacy import skipped, data directory does not exist: {}", dataDir);
            return;
        }

        List<Path> files;
        try (Stream<Path> stream = Files.list(dataDir)) {
            files = stream
                .filter(Files::isRegularFile)
                .filter(path -> path.getFileName().toString().toLowerCase().endsWith(".json"))
                .toList();
        } catch (Exception e) {
            log.error("Failed to list legacy JSON files in {}", dataDir, e);
            return;
        }

        int imported = 0;
        int skipped = 0;
        int failed = 0;

        for (Path file : files) {
            String fileName = file.getFileName().toString();
            String username = fileName.substring(0, fileName.length() - ".json".length());

            if (!USERNAME_PATTERN.matcher(username).matches()) {
                log.warn("Skip legacy file with invalid username: {}", fileName);
                skipped++;
                continue;
            }

            Path normalized = file.toAbsolutePath().normalize();
            if (!normalized.startsWith(dataDir)) {
                log.warn("Skip legacy file outside data directory: {}", normalized);
                skipped++;
                continue;
            }

            if (studentRepository.existsById(username)) {
                log.info("Skip legacy file, student already exists: {}", username);
                skipped++;
                continue;
            }

            try {
                Student student = objectMapper.readValue(normalized.toFile(), Student.class);
                student.setUsername(username);

                if (student.getPassword() == null || student.getPassword().isBlank()) {
                    log.warn("Skip legacy file without password: {}", fileName);
                    skipped++;
                    continue;
                }
                if (!passwordService.isHashed(student.getPassword())) {
                    student.setPassword(passwordService.encode(student.getPassword()));
                }

                normalizeStudent(student);
                studentRepository.save(student);
                imported++;
                log.info("Imported legacy student: {}", username);
            } catch (Exception e) {
                failed++;
                log.error("Failed to import legacy file: {}", fileName, e);
            }
        }

        log.info("Legacy import finished: imported={}, skipped={}, failed={}", imported, skipped, failed);
    }

    private void normalizeStudent(Student student) {
        if (student.getTimingExperiments() == null) {
            student.setTimingExperiments(new ArrayList<>());
        }
        if (student.getScoringExperiments() == null) {
            student.setScoringExperiments(new ArrayList<>());
        }
        if (student.getQuizResults() == null) {
            student.setQuizResults(new ArrayList<>());
        }

        Map<String, TimingExperiment> timingById = new LinkedHashMap<>();
        Map<String, Integer> maxAttemptByExperiment = new HashMap<>();
        for (TimingExperiment experiment : student.getTimingExperiments()) {
            if (experiment == null || experiment.getExperimentId() == null
                || experiment.getExperimentId().isBlank()) {
                log.warn("Skip timing experiment without experimentId for student {}", student.getUsername());
                continue;
            }
            experiment.setStudent(student);
            if (experiment.getSteps() == null) {
                experiment.setSteps(new HashMap<>());
            }

            // 旧 JSON 没有 attempt 字段；同一实验出现多次时按顺序补成 1、2、3…
            String experimentId = experiment.getExperimentId();
            int maxAttempt = maxAttemptByExperiment.getOrDefault(experimentId, 0);
            int attempt = experiment.getAttempt();
            if (attempt <= 0 || attempt <= maxAttempt) {
                attempt = maxAttempt + 1;
            }
            experiment.setAttempt(attempt);
            maxAttemptByExperiment.put(experimentId, attempt);

            timingById.put(experimentId + "#" + attempt, experiment);
        }
        student.setTimingExperiments(new ArrayList<>(timingById.values()));

        Map<String, ScoringExperiment> scoringById = new LinkedHashMap<>();
        for (ScoringExperiment experiment : student.getScoringExperiments()) {
            if (experiment == null || experiment.getExperimentId() == null
                || experiment.getExperimentId().isBlank()) {
                log.warn("Skip scoring experiment without experimentId for student {}", student.getUsername());
                continue;
            }
            experiment.setStudent(student);
            scoringById.put(experiment.getExperimentId(), experiment);
        }
        student.setScoringExperiments(new ArrayList<>(scoringById.values()));

        for (QuizResult quizResult : student.getQuizResults()) {
            if (quizResult != null) {
                quizResult.setStudent(student);
            }
        }
    }
}
