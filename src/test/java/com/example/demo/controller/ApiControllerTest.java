package com.example.demo.controller;

import com.example.demo.entity.Student;
import com.example.demo.entity.TimingExperiment;
import com.example.demo.repository.StudentRepository;
import com.example.demo.repository.TimingExperimentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiControllerTest {

    private static final String ADMIN_TOKEN = "test-token";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TimingExperimentRepository timingExperimentRepository;

    @Test
    void registerAndLogin() throws Exception {
        register("student1", "123456");

        mockMvc.perform(post("/api/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("username", "student1", "password", "123456"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("success"))
            .andExpect(jsonPath("$.message").value("登录成功"));

        Student stored = studentRepository.findById("student1").orElseThrow();
        assertThat(stored.getPassword()).startsWith("$2");
    }

    @Test
    void duplicateRegisterReturnsError() throws Exception {
        register("student1", "123456");

        mockMvc.perform(post("/api/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("username", "student1", "password", "123456"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("error"))
            .andExpect(jsonPath("$.message").value("用户名已存在"));
    }

    @Test
    void wrongPasswordReturnsError() throws Exception {
        register("student1", "123456");

        mockMvc.perform(post("/api/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("username", "student1", "password", "654321"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("error"))
            .andExpect(jsonPath("$.message").value("密码错误"));
    }

    @Test
    void pathTraversalUsernameIsRejected() throws Exception {
        mockMvc.perform(post("/api/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("username", "../evil", "password", "123456"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("error"));
    }

    @Test
    void heartbeatIncrementsLoginDuration() throws Exception {
        register("student1", "123456");

        mockMvc.perform(post("/api/heartbeat")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("username", "student1"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("success"));

        Student stored = studentRepository.findById("student1").orElseThrow();
        assertThat(stored.getLoginDuration()).isEqualTo(1);
    }

    @Test
    void experimentFlowRecordsTimeErrorAndStep() throws Exception {
        register("student1", "123456");

        recordExperimentTime("student1", "timing", "exp1", "startTime");
        recordExperimentTime("student1", "timing", "exp1", "endTime");

        mockMvc.perform(post("/api/addErrorCount")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("username", "student1", "experimentId", "exp1"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("success"));

        mockMvc.perform(post("/api/record-step-time")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of(
                    "username", "student1",
                    "experimentId", "exp1",
                    "stepName", "step1"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("success"));

        TimingExperiment experiment = latestTiming("student1", "exp1");
        assertThat(experiment.getStartTime()).isNotNull();
        assertThat(experiment.getEndTime()).isNotNull();
        assertThat(experiment.getErrorCount()).isEqualTo(1);
        assertThat(experiment.getSteps()).containsKey("step1");
    }

    @Test
    void startingExperimentAgainCreatesNewAttempt() throws Exception {
        register("student1", "123456");

        recordExperimentTime("student1", "timing", "exp1", "startTime");
        recordExperimentTime("student1", "timing", "exp1", "endTime");
        recordExperimentTime("student1", "timing", "exp1", "startTime");

        List<TimingExperiment> attempts = timingExperimentRepository
            .findByStudentUsernameOrderByExperimentIdAscAttemptAsc("student1");
        assertThat(attempts).hasSize(2);
        assertThat(attempts).extracting(TimingExperiment::getAttempt).containsExactly(1, 2);
        assertThat(attempts.get(1).getEndTime()).isNull();
    }

    @Test
    void legacyPlaintextPasswordIsUpgradedOnLogin() throws Exception {
        Student legacy = new Student();
        legacy.setUsername("legacy");
        legacy.setPassword("oldpass");
        legacy.setLoginDuration(0);
        legacy.setTimingExperiments(new ArrayList<>());
        legacy.setScoringExperiments(new ArrayList<>());
        legacy.setQuizResults(new ArrayList<>());
        studentRepository.save(legacy);

        mockMvc.perform(post("/api/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("username", "legacy", "password", "oldpass"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("success"));

        Student stored = studentRepository.findById("legacy").orElseThrow();
        assertThat(stored.getPassword()).startsWith("$2");
    }

    @Test
    void quizAndScoringFlow() throws Exception {
        register("student1", "123456");
        register("student2", "123456");

        recordQuiz("student1", 1, true);
        recordQuiz("student1", 2, false);
        recordQuiz("student1", 3, true);

        submitScore("student1", "quiz", 80);
        submitScore("student2", "quiz", 90);

        mockMvc.perform(get("/api/admin/students/student1")
                .header("X-Admin-Token", ADMIN_TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.username").value("student1"))
            .andExpect(jsonPath("$.quizResults.length()").value(3))
            .andExpect(jsonPath("$.scoringExperiments[0].score").value(80))
            .andExpect(jsonPath("$.scoringExperiments[0].rank").value(2));

        mockMvc.perform(get("/api/admin/students/student2")
                .header("X-Admin-Token", ADMIN_TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.scoringExperiments[0].rank").value(1));

        mockMvc.perform(get("/api/admin/students")
                .header("X-Admin-Token", ADMIN_TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].username").value("student1"))
            .andExpect(jsonPath("$[0].correctQuizCount").value(2));
    }

    @Test
    void adminEndpointsRequireToken() throws Exception {
        register("student1", "123456");

        mockMvc.perform(get("/api/admin/students"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value("error"));

        mockMvc.perform(get("/api/admin/students")
                .header("X-Admin-Token", "wrong-token"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void excelExportContainsRealSheets() throws Exception {
        register("student1", "123456");
        recordExperimentTime("student1", "timing", "exp1", "startTime");
        recordExperimentTime("student1", "timing", "exp1", "endTime");
        recordQuiz("student1", 1, true);
        submitScore("student1", "quiz", 88);

        byte[] bytes = mockMvc.perform(get("/download/excel"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsByteArray();

        assertThat(bytes).isNotEmpty();
        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertThat(workbook.getNumberOfSheets()).isEqualTo(4);
            assertThat(workbook.getSheet("学生汇总")).isNotNull();
            assertThat(workbook.getSheet("计时实验")).isNotNull();
            assertThat(workbook.getSheet("评分实验")).isNotNull();
            assertThat(workbook.getSheet("答题记录")).isNotNull();

            var summary = workbook.getSheet("学生汇总");
            assertThat(summary.getRow(1).getCell(0).getStringCellValue()).isEqualTo("student1");
            assertThat(summary.getRow(1).getCell(4).getNumericCellValue()).isEqualTo(1);
        }
    }

    private void register(String username, String password) throws Exception {
        mockMvc.perform(post("/api/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("username", username, "password", password))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("success"));
    }

    private void recordExperimentTime(String username, String type, String experimentId, String timeType)
        throws Exception {
        mockMvc.perform(post("/api/record-experiment-time")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of(
                    "username", username,
                    "experimentType", type,
                    "experimentId", experimentId,
                    "timeType", timeType
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("success"));
    }

    private void recordQuiz(String username, int questionId, boolean correct) throws Exception {
        mockMvc.perform(post("/api/record-quiz-result")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of(
                    "username", username,
                    "questionId", questionId,
                    "isCorrect", correct
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("success"));
    }

    private void submitScore(String username, String experimentId, int score) throws Exception {
        mockMvc.perform(post("/api/submit-score")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of(
                    "username", username,
                    "experimentId", experimentId,
                    "score", score
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("success"));
    }

    private TimingExperiment latestTiming(String username, String experimentId) {
        return timingExperimentRepository
            .findTopByStudentUsernameAndExperimentIdOrderByAttemptDesc(username, experimentId)
            .orElseThrow();
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
