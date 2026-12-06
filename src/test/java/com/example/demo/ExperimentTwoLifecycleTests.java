package com.example.demo;

import com.example.demo.controller.ApiController;
import com.example.demo.entity.Student;
import com.example.demo.entity.TimingExperiment;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class ExperimentTwoLifecycleTests {
    private static final String EXPERIMENT = "检测端口扫描攻击";
    @TempDir Path dataDirectory;
    private ApiController controller;
    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @BeforeEach
    void registerStudent() throws Exception {
        controller = new ApiController(dataDirectory.toString());
        Student student = new Student();
        student.setUsername("exp2-test");
        student.setPassword("test-password");
        assertEquals("success", controller.register(student).get("status"));
    }

    private Map<String, Object> time(String type) {
        return Map.of("username", "exp2-test", "experimentType", "timing",
                "experimentId", EXPERIMENT, "timeType", type);
    }

    private Map<String, String> step(String name) {
        return Map.of("username", "exp2-test", "experimentId", EXPERIMENT, "stepName", name);
    }

    private Map<String, String> answer() {
        return Map.of("username", "exp2-test", "experimentId", EXPERIMENT);
    }

    private Student storedStudent() throws Exception {
        return mapper.readValue(dataDirectory.resolve("exp2-test.json").toFile(), Student.class);
    }

    private TimingExperiment experiment() throws Exception {
        return storedStudent().getTimingExperiments().get(0);
    }

    @Test
    void rejectsOutOfOrderRequestsWithoutCreatingRecords() throws Exception {
        assertEquals("error", controller.recordExperimentTime(time("endTime")).get("status"));
        assertEquals("error", controller.recordExperimentTime(time("hintClickTime")).get("status"));
        assertEquals("error", controller.recordStepTime(step("tcp S")).get("status"));
        assertEquals("error", controller.incrementErrorCount(answer()).get("status"));
        assertTrue(storedStudent().getTimingExperiments().isEmpty());
    }

    @Test
    void requiresSuccessfulDetectionBeforeAnswering() throws Exception {
        assertEquals("started", controller.recordExperimentTime(time("startTime")).get("experimentState"));
        assertEquals("error", controller.recordExperimentTime(time("endTime")).get("status"));
        assertEquals("error", controller.incrementErrorCount(answer()).get("status"));
        assertEquals("error", controller.recordStepTime(step("arbitrary-step")).get("status"));
        assertEquals("success", controller.recordExperimentTime(time("hintClickTime")).get("status"));
        assertNull(experiment().getEndTime());
        assertTrue(experiment().getSteps().isEmpty());
    }

    @Test
    void completesOnceAndFreezesTheResult() throws Exception {
        controller.recordExperimentTime(time("startTime"));
        controller.recordStepTime(step("tcp S"));
        assertEquals("success", controller.incrementErrorCount(answer()).get("status"));
        assertEquals("completed", controller.recordExperimentTime(time("endTime")).get("experimentState"));
        TimingExperiment saved = experiment();
        assertNotNull(saved.getStartTime());
        assertNotNull(saved.getSteps().get("tcp S"));
        assertFalse(saved.getEndTime().isBefore(saved.getStartTime()));
        assertEquals("success", controller.recordExperimentTime(time("endTime")).get("status"));
        assertEquals("completed", controller.recordExperimentTime(time("startTime")).get("experimentState"));
        assertEquals("error", controller.incrementErrorCount(answer()).get("status"));
        assertEquals("error", controller.recordStepTime(step("tcp S")).get("status"));
        assertEquals("error", controller.recordExperimentTime(time("hintClickTime")).get("status"));
        assertEquals(saved, experiment());
    }

    @Test
    void resumesDetectedProgressAndKeepsFirstTimestamps() throws Exception {
        controller.recordExperimentTime(time("startTime"));
        controller.recordStepTime(step("tcp S"));
        TimingExperiment saved = experiment();
        assertEquals("detected", controller.recordExperimentTime(time("startTime")).get("experimentState"));
        assertEquals("success", controller.recordStepTime(step("tcp S")).get("status"));
        assertEquals(saved, experiment());
    }

    @Test
    void doesNotApplyExperimentTwoGatesToOtherExperiments() {
        Map<String, Object> other = Map.of("username", "exp2-test", "experimentType", "timing",
                "experimentId", "模拟端口扫描攻击", "timeType", "endTime");
        assertEquals("success", controller.recordExperimentTime(other).get("status"));
    }

    @Test
    void rejectsInvalidTypesAndReportsMissingUsers() {
        assertEquals("error", controller.recordExperimentTime(time("bad-type")).get("status"));
        assertEquals("error", controller.recordExperimentTime(Map.of("username", "exp2-test",
                "experimentType", "scoring", "experimentId", EXPERIMENT, "timeType", "startTime")).get("status"));
        assertEquals("error", controller.recordExperimentTime(Map.of("username", "missing",
                "experimentType", "timing", "experimentId", EXPERIMENT, "timeType", "startTime")).get("status"));
    }

    @Test
    void heartbeatAndAnswerUpdatesDoNotOverwriteEachOther() throws Exception {
        controller.recordExperimentTime(time("startTime"));
        controller.recordStepTime(step("tcp S"));
        var executor = Executors.newFixedThreadPool(4);
        try {
            List<Callable<Map<String, String>>> requests = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                requests.add(() -> controller.heartbeat(Map.of("username", "exp2-test")));
                requests.add(() -> controller.incrementErrorCount(answer()));
            }
            for (var result : executor.invokeAll(requests)) assertEquals("success", result.get().get("status"));
            assertEquals(10, storedStudent().getLoginDuration());
            assertEquals(10, experiment().getErrorCount());
            assertNotNull(experiment().getSteps().get("tcp S"));
        } finally {
            executor.shutdownNow();
        }
    }
}
