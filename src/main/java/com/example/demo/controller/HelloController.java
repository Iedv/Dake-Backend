package com.example.demo.controller;

import com.example.demo.entity.InputData;
import org.springframework.web.bind.annotation.*;

@CrossOrigin(origins = "http://localhost:1557")
@RestController
@RequestMapping("/api")
public class HelloController {

    @GetMapping("/hello")
    public String hello() {
        return "Hello, World!";
    }

    @PostMapping("/endpoint")
    public String handleInput(@RequestBody InputData inputData) {
        String input = inputData.getInput();
        System.out.println("Received input: " + input);

        // 这里可以添加处理逻辑
        return "Received: " + input;
    }
}
