package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ExperimentTimeRequest(
    @NotBlank(message = "用户名不能为空")
    @Pattern(regexp = "^[\\p{L}\\p{N}_-]{1,32}$", message = "用户名格式不正确")
    String username,

    @NotBlank(message = "实验类型不能为空")
    @Pattern(regexp = "timing|scoring", message = "实验类型无效")
    String experimentType,

    @NotBlank(message = "实验ID不能为空")
    @Size(max = 100, message = "实验ID过长")
    String experimentId,

    @NotBlank(message = "时间类型不能为空")
    @Pattern(regexp = "startTime|endTime|hintClickTime", message = "无效的时间类型")
    String timeType
) {
}
