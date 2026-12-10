package com.example.demo.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 服务端判题的请求：客户端只提交答案，不提交“是否正确”，由后端判定。
 */
public record QuizSubmitRequest(
    @NotBlank(message = "用户名不能为空")
    @Pattern(regexp = "^[\\p{L}\\p{N}_-]{1,32}$", message = "用户名格式不正确")
    String username,

    @NotNull(message = "题目ID不能为空")
    @Min(value = 0, message = "题目ID不能为负数")
    Integer questionId,

    @NotNull(message = "答案不能为空")
    @Size(max = 500, message = "答案过长")
    String answer
) {
}
