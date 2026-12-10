package com.example.demo.service;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 实时监控：仅保存在内存中，记录最近的心跳、累计心跳次数以及各实验的错误警报。
 * 这些是“实时”指标，进程重启后清空；历史数据仍由数据库中的字段（如 loginDuration）承担。
 */
@Service
public class MonitorService {

    /** 视为“在线”的心跳时间窗口（分钟）。 */
    private static final int ONLINE_WINDOW_MINUTES = 1;
    /** 超过该时长未心跳的用户会被从在线表移除（分钟）。 */
    private static final int RETENTION_MINUTES = 5;

    private final Map<String, LocalDateTime> onlineUsers = new ConcurrentHashMap<>();
    private final AtomicLong totalHeartbeats = new AtomicLong();
    private final Map<String, Long> errorAlerts = new ConcurrentHashMap<>();

    public void recordHeartbeat(String username) {
        if (username == null || username.isBlank()) {
            return;
        }
        onlineUsers.put(username, LocalDateTime.now());
        totalHeartbeats.incrementAndGet();
    }

    public void recordError(String experimentId) {
        if (experimentId == null || experimentId.isBlank()) {
            return;
        }
        errorAlerts.merge(experimentId, 1L, Long::sum);
    }

    public int getOnlineCount() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(ONLINE_WINDOW_MINUTES);
        return (int) onlineUsers.values().stream()
            .filter(time -> time.isAfter(cutoff))
            .count();
    }

    public long getTotalHeartbeats() {
        return totalHeartbeats.get();
    }

    public Map<String, Long> getErrorAlerts() {
        return new LinkedHashMap<>(errorAlerts);
    }

    public void cleanOfflineUsers() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(RETENTION_MINUTES);
        onlineUsers.entrySet().removeIf(entry -> entry.getValue().isBefore(cutoff));
    }
}
