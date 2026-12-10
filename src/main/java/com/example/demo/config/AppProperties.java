package com.example.demo.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String dataDir = "./data";
    private boolean importLegacyJson = false;
    private String adminToken = "";

    /**
     * 服务端判题的参考答案，键为题目 ID（字符串），值为正确答案。
     * 留空时使用 {@code QuizQuestionBank} 内置的示例题库。
     */
    private Map<String, String> quizAnswers = new LinkedHashMap<>();
}
