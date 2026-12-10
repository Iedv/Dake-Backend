package com.example.demo.dto;

import java.util.Map;

/**
 * 综合数据大屏响应：实时监控（内存）+ 历史统计（数据库）。
 */
public record DashboardResponse(
    String status,
    int onlineUsers,
    long totalHeartbeats,
    long totalRegistered,
    Double averageScore,
    String topStudent,
    Map<String, Long> errorAlerts
) {
}
