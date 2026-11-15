package com.example.demo.controller;

import com.example.demo.entity.Student;
import com.example.demo.entity.TimingExperiment;
import com.example.demo.entity.ScoringExperiment;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Value;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.nio.file.Path;
import java.time.LocalDateTime;

import java.io.IOException;
import java.nio.file.Files;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api")
public class ApiController {

    private final Path dataDir;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public ApiController(@Value("${app.data-dir:./tmp}") String dataDirectory) throws IOException {
        dataDir = Path.of(dataDirectory);
        Files.createDirectories(dataDir);
        objectMapper.registerModule(new JavaTimeModule());
    }

    @PostMapping("/register")
    public Map<String, String> register(@RequestBody Student student) {
        Map<String, String> response = new HashMap<>();
        Path filePath = dataDir.resolve(student.getUsername() + ".json");

        if (Files.exists(filePath)) {
            response.put("status", "error");
            response.put("message", "用户名已存在");
            return response;
        }

        // 初始化学生数据
        student.setLoginDuration(0);
        student.setTimingExperiments(new ArrayList<>());
        student.setScoringExperiments(new ArrayList<>());
        student.setQuizResults(new ArrayList<>());

        try {
            objectMapper.writeValue(filePath.toFile(), student);
            response.put("status", "success");
            response.put("message", "注册成功");
        } catch (IOException e) {
            response.put("status", "error");
            response.put("message", "文件写入失败");
            e.printStackTrace();
        }

        return response;
    }

    @PostMapping("/login")
    public Map<String, String> login(@RequestBody Student student) {
        Map<String, String> response = new HashMap<>();
        Path filePath = dataDir.resolve(student.getUsername() + ".json");

        if (!Files.exists(filePath)) {
            response.put("status", "error");
            response.put("message", "用户名不存在");
            return response;
        }

        try {
            // 读取用户数据
            Student storedStudent = objectMapper.readValue(filePath.toFile(), Student.class);

            // 检查密码是否正确
            if (storedStudent.getPassword().equals(student.getPassword())) {
                response.put("status", "success");
                response.put("message", "登录成功");
            } else {
                response.put("status", "error");
                response.put("message", "密码错误");
            }
        } catch (IOException e) {
            response.put("status", "error");
            response.put("message", "文件读取失败");
            e.printStackTrace();
        }

        return response;
    }

    @PostMapping("/heartbeat")
    public Map<String, String> heartbeat(@RequestBody Map<String, String> request) {
        Map<String, String> response = new HashMap<>();
        String username = request.get("username");
        Path filePath = dataDir.resolve(username + ".json");

        if (!Files.exists(filePath)) {
            response.put("status", "error");
            response.put("message", "用户名不存在");
            return response;
        }

        try {
            // 读取用户数据
            Student student = objectMapper.readValue(filePath.toFile(), Student.class);

            // 更新登录时长
            student.setLoginDuration(student.getLoginDuration() + 1);

            // 写回文件
            objectMapper.writeValue(filePath.toFile(), student);

            response.put("status", "success");
            response.put("message", "心跳包处理成功");
        } catch (IOException e) {
            response.put("status", "error");
            response.put("message", "文件读写失败");
            e.printStackTrace();
        }

        return response;
    }

    @PostMapping("/record-experiment-time")
    public Map<String, String> recordExperimentTime(@RequestBody Map<String, Object> request) {
        Map<String, String> response = new HashMap<>();
        String username = (String) request.get("username");
        String experimentType = (String) request.get("experimentType");
        String experimentId = (String) request.get("experimentId");
        String timeType = (String) request.get("timeType"); // 时间类型：startTime, endTime, hintClickTime

        Path filePath = dataDir.resolve(username + ".json");

        if (!Files.exists(filePath)) {
            response.put("status", "error");
            response.put("message", "学生不存在");
            return response;
        }

        try {
            // 读取学生数据
            Student student = objectMapper.readValue(filePath.toFile(), Student.class);

            // 根据实验类型分别处理
            if ("timing".equals(experimentType)) {
                handleTimingExperimentTime(student.getTimingExperiments(), experimentId, timeType);
            } else if ("scoring".equals(experimentType)) {
                handleScoringExperimentTime(student.getScoringExperiments(), experimentId, timeType);
            } else {
                response.put("status", "error");
                response.put("message", "实验类型无效");
                return response;
            }

            // 保存更新后的学生数据
            objectMapper.writeValue(filePath.toFile(), student);
            response.put("status", "success");
            response.put("message", "时间记录成功");
        } catch (IOException e) {
            response.put("status", "error");
            response.put("message", "文件读取或写入失败");
            e.printStackTrace();
        }

        return response;
    }

    /**
     * 处理 TimingExperiment 类型的时间记录
     */
    private void handleTimingExperimentTime(List<TimingExperiment> experiments, String experimentId, String timeType) {
        TimingExperiment experiment = findOrCreateTimingExperiment(experiments, experimentId);
        LocalDateTime currentTime = LocalDateTime.now();

        switch (timeType) {
            case "startTime":
                if (experiment.getStartTime() == null) {
                    experiment.setStartTime(currentTime);
                }
                break;
            case "endTime":
                if (experiment.getEndTime() == null) {
                    experiment.setEndTime(currentTime);
                }
                break;
            case "hintClickTime":
                if (experiment.getHintClickTime() == null) {
                    experiment.setHintClickTime(currentTime);
                }
                break;
            default:
                throw new IllegalArgumentException("无效的时间类型: " + timeType);
        }
    }

    /**
     * 处理 ScoringExperiment 类型的时间记录
     */
    private void handleScoringExperimentTime(List<ScoringExperiment> experiments, String experimentId, String timeType) {
        ScoringExperiment experiment = findOrCreateScoringExperiment(experiments, experimentId);
        LocalDateTime currentTime = LocalDateTime.now();

        switch (timeType) {
            case "startTime":
                if (experiment.getStartTime() == null) {
                    experiment.setStartTime(currentTime);
                }
                break;
            case "endTime":
                if (experiment.getEndTime() == null) {
                    experiment.setEndTime(currentTime);
                }
                break;
            default:
                throw new IllegalArgumentException("无效的时间类型: " + timeType);
        }
    }

    /**
     * 查找或创建 TimingExperiment
     */
    private TimingExperiment findOrCreateTimingExperiment(List<TimingExperiment> experiments, String experimentId) {
        for (TimingExperiment experiment : experiments) {
            if (experiment.getExperimentId().equals(experimentId)) {
                return experiment;
            }
        }

        TimingExperiment newExperiment = new TimingExperiment();
        newExperiment.setExperimentId(experimentId);
        experiments.add(newExperiment);
        return newExperiment;
    }

    /**
     * 查找或创建 ScoringExperiment
     */
    private ScoringExperiment findOrCreateScoringExperiment(List<ScoringExperiment> experiments, String experimentId) {
        for (ScoringExperiment experiment : experiments) {
            if (experiment.getExperimentId().equals(experimentId)) {
                return experiment;
            }
        }

        ScoringExperiment newExperiment = new ScoringExperiment();
        newExperiment.setExperimentId(experimentId);
        experiments.add(newExperiment);
        return newExperiment;
    }


    @PostMapping("/addErrorCount")
    public Map<String, String> incrementErrorCount(@RequestBody Map<String, String> request) {
        Map<String, String> response = new HashMap<>();
        String username = request.get("username");
        String experimentId = request.get("experimentId");
        Path filePath = dataDir.resolve(username + ".json");

        if (!Files.exists(filePath)) {
            response.put("status", "error");
            response.put("message", "用户不存在");
            return response;
        }

        try {
            // 读取学生数据
            Student student = objectMapper.readValue(filePath.toFile(), Student.class);
            List<TimingExperiment> timingExperiments = student.getTimingExperiments();

            // 查找对应的实验
            TimingExperiment targetExperiment = null;
            for (TimingExperiment experiment : timingExperiments) {
                if (experiment.getExperimentId().equals(experimentId)) {
                    targetExperiment = experiment;
                    break;
                }
            }

            if (targetExperiment == null) {
                response.put("status", "error");
                response.put("message", "实验ID不存在");
                return response;
            }

            // 增加错误次数
            targetExperiment.setErrorCount(targetExperiment.getErrorCount() + 1);

            // 写回文件
            objectMapper.writeValue(filePath.toFile(), student);
            response.put("status", "success");
            response.put("message", "错误次数增加成功");

        } catch (IOException e) {
            response.put("status", "error");
            response.put("message", "文件读写失败");
            e.printStackTrace();
        }

        return response;
    }

    @PostMapping("/record-step-time")
    public Map<String, String> recordStepTime(@RequestBody Map<String, String> request) {
        Map<String, String> response = new HashMap<>();
        String username = request.get("username");
        String experimentId = request.get("experimentId");
        String stepName = request.get("stepName");
        Path filePath = dataDir.resolve(username + ".json");

        if (!Files.exists(filePath)) {
            response.put("status", "error");
            response.put("message", "用户不存在");
            return response;
        }

        try {
            // 读取学生数据
            Student student = objectMapper.readValue(filePath.toFile(), Student.class);
            List<TimingExperiment> timingExperiments = student.getTimingExperiments();

            // 查找对应的实验
            TimingExperiment targetExperiment = null;
            for (TimingExperiment experiment : timingExperiments) {
                if (experiment.getExperimentId().equals(experimentId)) {
                    targetExperiment = experiment;
                    break;
                }
            }

            if (targetExperiment == null) {
                response.put("status", "error");
                response.put("message", "实验ID不存在");
                return response;
            }

            // 检查步骤名是否已经存在
            if (!targetExperiment.getSteps().containsKey(stepName)) {
                // 如果步骤名不存在，则记录当前时间
                targetExperiment.getSteps().put(stepName, LocalDateTime.now());
            }

            // 写回文件
            objectMapper.writeValue(filePath.toFile(), student);
            response.put("status", "success");
            response.put("message", "步骤时间记录成功");

        } catch (IOException e) {
            response.put("status", "error");
            response.put("message", "文件读写失败");
            e.printStackTrace();
        }

        return response;
    }
}
