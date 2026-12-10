package com.example.demo.service;

import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.RegisterRequest;
import com.example.demo.entity.Student;
import com.example.demo.exception.BusinessException;
import com.example.demo.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;

@Service
@RequiredArgsConstructor
public class StudentService {

    private final StudentRepository studentRepository;
    private final PasswordService passwordService;
    private final MonitorService monitorService;

    @Transactional
    public void register(RegisterRequest request) {
        if (studentRepository.existsById(request.username())) {
            throw new BusinessException("用户名已存在");
        }

        Student student = new Student();
        student.setUsername(request.username());
        student.setPassword(passwordService.encode(request.password()));
        student.setLoginDuration(0);
        student.setTimingExperiments(new ArrayList<>());
        student.setScoringExperiments(new ArrayList<>());
        student.setQuizResults(new ArrayList<>());

        try {
            // saveAndFlush 让唯一约束错误在事务内立即暴露，便于返回“用户名已存在”
            studentRepository.saveAndFlush(student);
        } catch (DataIntegrityViolationException e) {
            // 并发注册时数据库唯一约束兜底
            throw new BusinessException("用户名已存在");
        }
    }

    @Transactional
    public void login(LoginRequest request) {
        Student student = studentRepository.findById(request.username())
            .orElseThrow(() -> new BusinessException("用户名不存在"));

        if (!passwordService.matches(request.password(), student.getPassword())) {
            throw new BusinessException("密码错误");
        }

        // 旧数据是明文密码时，登录成功后自动升级为 BCrypt
        if (!passwordService.isHashed(student.getPassword())) {
            student.setPassword(passwordService.encode(request.password()));
        }
    }

    @Transactional
    public void heartbeat(String username) {
        int updated = studentRepository.incrementLoginDuration(username);
        if (updated == 0) {
            throw new BusinessException("用户名不存在");
        }
        // 实时监控：记录本次心跳（内存态，不影响数据库写入）
        monitorService.recordHeartbeat(username);
    }
}
