package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LoginRequest(
    @NotBlank(message = "用户名不能为空")
    @Pattern(regexp = "^[\\p{L}\\p{N}_-]{1,32}$", message = "用户名格式不正确")
    String username,

    @NotBlank(message = "密码不能为空")
    @Size(max = 72, message = "密码过长")
    String password
) {
}
