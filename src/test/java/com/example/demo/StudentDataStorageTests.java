package com.example.demo;

import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.RegisterRequest;
import com.example.demo.exception.BusinessException;
import com.example.demo.repository.StudentRepository;
import com.example.demo.service.StudentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class StudentDataStorageTests {

    @Autowired
    private StudentService studentService;

    @Autowired
    private StudentRepository studentRepository;

    @Test
    void persistsAndAuthenticatesRegisteredStudent() {
        RegisterRequest register = new RegisterRequest("storage-test", "test-password");
        studentService.register(register);

        assertTrue(studentRepository.existsById("storage-test"));
        assertDoesNotThrow(() -> studentService.login(new LoginRequest("storage-test", "test-password")));
        assertThrows(BusinessException.class, () -> studentService.register(register));
    }
}
