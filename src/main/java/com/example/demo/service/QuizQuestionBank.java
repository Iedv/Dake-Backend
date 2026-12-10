package com.example.demo.service;

import com.example.demo.config.AppProperties;
import com.example.demo.exception.BusinessException;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 服务端判题使用的参考答案表。
 * 默认内置示例题库（与改进版一致，部署时应替换为真实题库），
 * 可通过 application.properties 的 {@code app.quiz-answers.<id>=<答案>} 覆盖或扩展。
 */
@Service
public class QuizQuestionBank {

    private final Map<String, String> answers = new HashMap<>();

    public QuizQuestionBank(AppProperties appProperties) {
        // 内置示例题库
        answers.put("1", "不要点击陌生链接");
        answers.put("2", "定期更新系统补丁");

        Map<String, String> configured = appProperties.getQuizAnswers();
        if (configured != null) {
            configured.forEach((key, value) -> {
                if (key != null && value != null) {
                    answers.put(key.trim(), value.trim());
                }
            });
        }
    }

    /**
     * 判断答案是否正确。
     *
     * @throws BusinessException 题目 ID 不在题库中
     */
    public boolean isCorrect(int questionId, String answer) {
        String expected = answers.get(String.valueOf(questionId));
        if (expected == null) {
            throw new BusinessException("题目不存在");
        }
        return expected.equals(answer == null ? null : answer.trim());
    }
}
