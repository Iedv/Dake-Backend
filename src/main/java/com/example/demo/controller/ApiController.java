package com.example.demo.controller;

import com.example.demo.dto.ApiResponse;
import com.example.demo.dto.ErrorCountRequest;
import com.example.demo.dto.ExperimentTimeRequest;
import com.example.demo.dto.HeartbeatRequest;
import com.example.demo.dto.LeaderboardResponse;
import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.QuizResultRequest;
import com.example.demo.dto.QuizSubmitRequest;
import com.example.demo.dto.QuizSubmitResponse;
import com.example.demo.dto.RegisterRequest;
import com.example.demo.dto.ScoringSubmitRequest;
import com.example.demo.dto.ScoringSubmitResponse;
import com.example.demo.dto.StepTimeRequest;
import com.example.demo.service.ExperimentService;
import com.example.demo.service.QuizService;
import com.example.demo.service.ScoringService;
import com.example.demo.service.StatisticsService;
import com.example.demo.service.StudentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ApiController {

    private final StudentService studentService;
    private final ExperimentService experimentService;
    private final QuizService quizService;
    private final ScoringService scoringService;
    private final StatisticsService statisticsService;

    @PostMapping("/register")
    public ApiResponse register(@Valid @RequestBody RegisterRequest request) {
        studentService.register(request);
        return ApiResponse.success("注册成功");
    }

    @PostMapping("/login")
    public ApiResponse login(@Valid @RequestBody LoginRequest request) {
        studentService.login(request);
        return ApiResponse.success("登录成功");
    }

    @PostMapping("/heartbeat")
    public ApiResponse heartbeat(@Valid @RequestBody HeartbeatRequest request) {
        studentService.heartbeat(request.username());
        return ApiResponse.success("心跳包处理成功");
    }

    @PostMapping("/record-experiment-time")
    public ApiResponse recordExperimentTime(@Valid @RequestBody ExperimentTimeRequest request) {
        String experimentState = experimentService.recordExperimentTime(request);
        return ApiResponse.success("时间记录成功", experimentState);
    }

    @PostMapping("/addErrorCount")
    public ApiResponse incrementErrorCount(@Valid @RequestBody ErrorCountRequest request) {
        experimentService.incrementErrorCount(request.username(), request.experimentId());
        return ApiResponse.success("错误次数增加成功");
    }

    @PostMapping("/record-step-time")
    public ApiResponse recordStepTime(@Valid @RequestBody StepTimeRequest request) {
        experimentService.recordStepTime(request.username(), request.experimentId(), request.stepName());
        return ApiResponse.success("步骤时间记录成功");
    }

    @PostMapping("/record-quiz-result")
    public ApiResponse recordQuizResult(@Valid @RequestBody QuizResultRequest request) {
        quizService.recordQuizResult(request);
        return ApiResponse.success("答题结果记录成功");
    }

    @PostMapping("/submit-score")
    public ScoringSubmitResponse submitScore(@Valid @RequestBody ScoringSubmitRequest request) {
        int rank = scoringService.submitScore(request);
        return ScoringSubmitResponse.success("评分提交成功", rank);
    }

    /**
     * 服务端判题：客户端只提交答案，后端判定对错并落库（新增接口，不影响原有接口）。
     */
    @PostMapping("/submit-quiz")
    public QuizSubmitResponse submitQuiz(@Valid @RequestBody QuizSubmitRequest request) {
        boolean correct = quizService.submitQuiz(request);
        return QuizSubmitResponse.result(correct);
    }

    /**
     * 排行榜：按评分实验总分降序，默认前 10 名（可通过 limit 调整，最大 100）。
     */
    @GetMapping("/leaderboard")
    public LeaderboardResponse leaderboard(@RequestParam(defaultValue = "10") int limit) {
        return new LeaderboardResponse("success", statisticsService.leaderboard(limit));
    }
}
