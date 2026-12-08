package com.example.demo;

import com.example.demo.entity.Student;
import com.example.demo.entity.TimingExperiment;
import com.example.demo.repository.StudentRepository;
import com.example.demo.repository.TimingExperimentRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ExperimentTwoLifecycleTests {

    private static final String USERNAME = "exp2-test";
    private static final String EXPERIMENT = "检测端口扫描攻击";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TimingExperimentRepository timingExperimentRepository;

    @BeforeEach
    void registerStudent() throws Exception {
        cleanup();
        Map<String, Object> resp = postJson("/api/register",
            Map.of("username", USERNAME, "password", "123"));
        assertEquals("success", resp.get("status"));
    }

    @AfterEach
    void cleanup() {
        if (studentRepository.existsById(USERNAME)) {
            studentRepository.deleteById(USERNAME);
        }
    }

    private Map<String, Object> time(String type) {
        return Map.of(
            "username", USERNAME,
            "experimentType", "timing",
            "experimentId", EXPERIMENT,
            "timeType", type
        );
    }

    private Map<String, Object> step(String name) {
        return Map.of("username", USERNAME, "experimentId", EXPERIMENT, "stepName", name);
    }

    private Map<String, Object> answer() {
        return Map.of("username", USERNAME, "experimentId", EXPERIMENT);
    }

    private Map<String, Object> postJson(String path, Map<String, Object> body) throws Exception {
        String response = mockMvc.perform(post(path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readValue(response, new TypeReference<>() {});
    }

    private Student storedStudent() {
        return studentRepository.findById(USERNAME).orElseThrow();
    }

    private List<TimingExperiment> experiments() {
        return timingExperimentRepository.findByStudentUsernameOrderByExperimentIdAscAttemptAsc(USERNAME);
    }

    private TimingExperiment experiment() {
        return timingExperimentRepository
            .findTopByStudentUsernameAndExperimentIdOrderByAttemptDesc(USERNAME, EXPERIMENT)
            .orElseThrow();
    }

    @Test
    void rejectsOutOfOrderRequestsWithoutCreatingRecords() throws Exception {
        assertEquals("error", postJson("/api/record-experiment-time", time("endTime")).get("status"));
        assertEquals("error", postJson("/api/record-experiment-time", time("hintClickTime")).get("status"));
        assertEquals("error", postJson("/api/record-step-time", step("tcp S")).get("status"));
        assertEquals("error", postJson("/api/addErrorCount", answer()).get("status"));
        assertTrue(experiments().isEmpty());
    }

    @Test
    void requiresSuccessfulDetectionBeforeAnswering() throws Exception {
        assertEquals("started", postJson("/api/record-experiment-time", time("startTime")).get("experimentState"));
        assertEquals("error", postJson("/api/record-experiment-time", time("endTime")).get("status"));
        assertEquals("error", postJson("/api/addErrorCount", answer()).get("status"));
        assertEquals("error", postJson("/api/record-step-time", step("arbitrary-step")).get("status"));
        assertEquals("success", postJson("/api/record-experiment-time", time("hintClickTime")).get("status"));
        assertNull(experiment().getEndTime());
        assertTrue(experiment().getSteps().isEmpty());
    }

    @Test
    void completesOnceAndFreezesTheResult() throws Exception {
        postJson("/api/record-experiment-time", time("startTime"));
        postJson("/api/record-step-time", step("tcp S"));
        assertEquals("success", postJson("/api/addErrorCount", answer()).get("status"));
        assertEquals("completed", postJson("/api/record-experiment-time", time("endTime")).get("experimentState"));

        TimingExperiment saved = experiment();
        assertNotNull(saved.getStartTime());
        assertNotNull(saved.getSteps().get("tcp S"));
        assertFalse(saved.getEndTime().isBefore(saved.getStartTime()));

        assertEquals("success", postJson("/api/record-experiment-time", time("endTime")).get("status"));
        assertEquals("completed", postJson("/api/record-experiment-time", time("startTime")).get("experimentState"));
        assertEquals("error", postJson("/api/addErrorCount", answer()).get("status"));
        assertEquals("error", postJson("/api/record-step-time", step("tcp S")).get("status"));
        assertEquals("error", postJson("/api/record-experiment-time", time("hintClickTime")).get("status"));

        assertEquals(1, experiments().size());
        TimingExperiment after = experiment();
        assertEquals(saved.getStartTime(), after.getStartTime());
        assertEquals(saved.getEndTime(), after.getEndTime());
        assertEquals(saved.getErrorCount(), after.getErrorCount());
    }

    @Test
    void resumesDetectedProgressAndKeepsFirstTimestamps() throws Exception {
        postJson("/api/record-experiment-time", time("startTime"));
        postJson("/api/record-step-time", step("tcp S"));
        TimingExperiment saved = experiment();

        assertEquals("detected", postJson("/api/record-experiment-time", time("startTime")).get("experimentState"));
        assertEquals("success", postJson("/api/record-step-time", step("tcp S")).get("status"));

        assertEquals(1, experiments().size());
        TimingExperiment after = experiment();
        assertEquals(saved.getStartTime(), after.getStartTime());
        assertEquals(saved.getSteps().get("tcp S"), after.getSteps().get("tcp S"));
    }

    @Test
    void doesNotApplyExperimentTwoGatesToOtherExperiments() throws Exception {
        Map<String, Object> other = Map.of(
            "username", USERNAME,
            "experimentType", "timing",
            "experimentId", "模拟端口扫描攻击",
            "timeType", "endTime"
        );
        Map<String, Object> resp = postJson("/api/record-experiment-time", other);
        assertEquals("success", resp.get("status"));
        assertNull(resp.get("experimentState"));
    }

    @Test
    void rejectsInvalidTypesAndReportsMissingUsers() throws Exception {
        assertEquals("error", postJson("/api/record-experiment-time", time("bad-type")).get("status"));
        assertEquals("error", postJson("/api/record-experiment-time", Map.of(
            "username", USERNAME,
            "experimentType", "scoring",
            "experimentId", EXPERIMENT,
            "timeType", "startTime"
        )).get("status"));
        assertEquals("error", postJson("/api/record-experiment-time", Map.of(
            "username", "missing",
            "experimentType", "timing",
            "experimentId", EXPERIMENT,
            "timeType", "startTime"
        )).get("status"));
    }

    @Test
    void heartbeatAndAnswerUpdatesDoNotOverwriteEachOther() throws Exception {
        postJson("/api/record-experiment-time", time("startTime"));
        postJson("/api/record-step-time", step("tcp S"));

        var executor = Executors.newFixedThreadPool(4);
        try {
            List<Callable<Map<String, Object>>> requests = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                requests.add(() -> postJson("/api/heartbeat", Map.of("username", USERNAME)));
                requests.add(() -> postJson("/api/addErrorCount", answer()));
            }
            for (var result : executor.invokeAll(requests)) {
                assertEquals("success", result.get().get("status"));
            }
            assertEquals(10, storedStudent().getLoginDuration());
            assertEquals(10, experiment().getErrorCount());
            assertNotNull(experiment().getSteps().get("tcp S"));
        } finally {
            executor.shutdownNow();
        }
    }
}
