package com.example.demo;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 覆盖新增功能：服务端判题、综合大屏、排行榜。
 * 原有接口的行为由既有测试类覆盖，此处不重复。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class NewFeaturesTests {

    private static final String ADMIN_TOKEN = "test-token";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void submitQuizGradesOnServerAndRecordsResult() throws Exception {
        register("quiz-user", "123456");

        mockMvc.perform(post("/api/submit-quiz")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of(
                    "username", "quiz-user",
                    "questionId", 1,
                    "answer", "不要点击陌生链接"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("success"))
            .andExpect(jsonPath("$.isCorrect").value(true));

        mockMvc.perform(post("/api/submit-quiz")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of(
                    "username", "quiz-user",
                    "questionId", 1,
                    "answer", "随便写一个错误答案"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("success"))
            .andExpect(jsonPath("$.isCorrect").value(false));

        // 服务端判题会像 record-quiz-result 一样落库
        mockMvc.perform(get("/api/admin/students/quiz-user")
                .header("X-Admin-Token", ADMIN_TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.quizResults.length()").value(2));

        // 题库中不存在的题目应返回业务错误
        mockMvc.perform(post("/api/submit-quiz")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of(
                    "username", "quiz-user",
                    "questionId", 999,
                    "answer", "x"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("error"));
    }

    @Test
    void dashboardIsProtectedAndReportsStats() throws Exception {
        register("dash-user", "123456");
        heartbeat("dash-user");

        mockMvc.perform(get("/api/admin/dashboard"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value("error"));

        mockMvc.perform(get("/api/admin/dashboard")
                .header("X-Admin-Token", ADMIN_TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("success"))
            .andExpect(jsonPath("$.onlineUsers").isNumber())
            .andExpect(jsonPath("$.totalHeartbeats").isNumber())
            .andExpect(jsonPath("$.totalRegistered").isNumber())
            .andExpect(jsonPath("$.topStudent").isString());
    }

    @Test
    void leaderboardRanksByTotalScore() throws Exception {
        register("lead-a", "123456");
        register("lead-b", "123456");
        submitScore("lead-a", "quiz", 60);
        submitScore("lead-a", "quiz-2", 50); // 合计 110
        submitScore("lead-b", "quiz", 90);   // 合计 90

        mockMvc.perform(get("/api/leaderboard"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("success"))
            .andExpect(jsonPath("$.data[0].username").value("lead-a"))
            .andExpect(jsonPath("$.data[0].score").value(110))
            .andExpect(jsonPath("$.data[0].rank").value(1))
            .andExpect(jsonPath("$.data[1].username").value("lead-b"))
            .andExpect(jsonPath("$.data[1].rank").value(2));
    }

    private void register(String username, String password) throws Exception {
        mockMvc.perform(post("/api/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("username", username, "password", password))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("success"));
    }

    private void heartbeat(String username) throws Exception {
        mockMvc.perform(post("/api/heartbeat")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("username", username))))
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

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
