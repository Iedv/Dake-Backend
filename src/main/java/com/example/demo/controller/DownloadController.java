package com.example.demo.controller;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
@CrossOrigin(origins = "*")
@RestController
public class DownloadController {

    // 1. 静态文件下载（提前准备好Excel文件放在resources目录下）
    @GetMapping("/download/excel")
    public ResponseEntity<Resource> downloadStaticExcel() throws IOException {
        ClassPathResource file = new ClassPathResource("static/实验数据.xlsx");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=example.xlsx")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(file);
    }
}
