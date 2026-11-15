package com.example.demo;

import com.example.demo.controller.ApiController;
import com.example.demo.entity.Student;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class StudentDataStorageTests {
    @TempDir
    Path temporaryDirectory;

    @Test
    void createsDataDirectoryAndReadsRegisteredStudent() throws Exception {
        Path dataDirectory = temporaryDirectory.resolve("nested/students");
        ApiController controller = new ApiController(dataDirectory.toString());
        Student student = new Student();
        student.setUsername("storage-test");
        student.setPassword("test-password");

        assertEquals("success", controller.register(student).get("status"));
        assertTrue(Files.isRegularFile(dataDirectory.resolve("storage-test.json")));
        assertEquals("success", controller.login(student).get("status"));
        assertEquals("error", controller.register(student).get("status"));
    }
}
