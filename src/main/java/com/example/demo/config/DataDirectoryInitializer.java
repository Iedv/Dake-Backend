package com.example.demo.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataDirectoryInitializer {

    private final AppProperties appProperties;

    @PostConstruct
    public void init() {
        Path dataDir = Path.of(appProperties.getDataDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(dataDir);
            log.info("Data directory ready: {}", dataDir);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建数据目录: " + dataDir, e);
        }
    }
}
