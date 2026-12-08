package com.example.demo.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 从阶段 2 的数据库升级到阶段 3 时，删除旧的
 * (student_username, experiment_id) 唯一约束，
 * 否则同一实验无法记录多次尝试。
 */
@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class LegacySchemaMigration implements ApplicationRunner {

    private static final String OLD_CONSTRAINT = "uk_timing_student_experiment";

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS "
                    + "WHERE UPPER(CONSTRAINT_NAME) = UPPER(?)",
                Integer.class,
                OLD_CONSTRAINT
            );
            if (count != null && count > 0) {
                jdbcTemplate.execute(
                    "ALTER TABLE timing_experiments DROP CONSTRAINT " + OLD_CONSTRAINT
                );
                log.info("Dropped legacy timing experiment unique constraint: {}", OLD_CONSTRAINT);
            }
        } catch (Exception e) {
            // 新数据库或非 H2 数据库没有这个旧约束，忽略即可
            log.debug("Legacy schema migration skipped: {}", e.getMessage());
        }
    }
}
