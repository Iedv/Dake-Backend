package com.example.demo.dto;

public record QuizSubmitResponse(String status, String message, Boolean isCorrect) {

    public static QuizSubmitResponse result(boolean correct) {
        return new QuizSubmitResponse(
            "success",
            correct ? "回答正确" : "回答错误，请再试一次",
            correct
        );
    }
}
