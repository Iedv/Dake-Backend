package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank(message = "用户名不能为空")
    @Pattern(
        regexp = "^[\\p{L}\\p{N}_-]{1,32}$",
        message = "用户名只能包含中文、字母、数字、下划线或短横线，长度 1-32"
    )
    String username,

    @NotBlank(message = "密码不能为空")
    @Size(min = 1, max = 72, message = "密码长度需在 1-72 位之间")
    String password
) {
}
