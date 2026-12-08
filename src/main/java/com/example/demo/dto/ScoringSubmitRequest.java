package com.example.demo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ScoringSubmitRequest(
    @NotBlank(message = "用户名不能为空")
    @Pattern(regexp = "^[\\p{L}\\p{N}_-]{1,32}$", message = "用户名格式不正确")
    String username,

    @NotBlank(message = "实验ID不能为空")
    @Size(max = 100, message = "实验ID过长")
    String experimentId,

    @NotNull(message = "分数不能为空")
    @Min(value = 0, message = "分数不能为负数")
    @Max(value = 100000, message = "分数过大")
    Integer score
) {
}
