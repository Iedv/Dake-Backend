package com.example.demo.service;

import com.example.demo.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
@RequiredArgsConstructor
public class PasswordService {

    private static final int BCRYPT_MAX_BYTES = 72;

    private final PasswordEncoder passwordEncoder;

    public String encode(String rawPassword) {
        validateLength(rawPassword);
        return passwordEncoder.encode(rawPassword);
    }

    public boolean matches(String rawPassword, String storedPassword) {
        if (rawPassword == null || storedPassword == null) {
            return false;
        }
        if (isHashed(storedPassword)) {
            if (rawPassword.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
                return false;
            }
            return passwordEncoder.matches(rawPassword, storedPassword);
        }
        // 兼容旧版明文密码
        return MessageDigest.isEqual(
            rawPassword.getBytes(StandardCharsets.UTF_8),
            storedPassword.getBytes(StandardCharsets.UTF_8)
        );
    }

    public boolean isHashed(String password) {
        return password != null
            && (password.startsWith("$2a$")
            || password.startsWith("$2b$")
            || password.startsWith("$2y$"));
    }

    private void validateLength(String rawPassword) {
        if (rawPassword == null) {
            throw new BusinessException("密码不能为空");
        }
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new BusinessException("密码过长（最多 72 字节）");
        }
    }
}
