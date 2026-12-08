package com.example.demo.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record QuizResultRequest(
    @NotBlank(message = "用户名不能为空")
    @Pattern(regexp = "^[\\p{L}\\p{N}_-]{1,32}$", message = "用户名格式不正确")
    String username,

    @NotNull(message = "题目ID不能为空")
    @Min(value = 0, message = "题目ID不能为负数")
    Integer questionId,

    @JsonAlias("correct")
    @NotNull(message = "是否正确不能为空")
    Boolean isCorrect
) {
}
