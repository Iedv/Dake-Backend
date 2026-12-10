package com.example.demo.controller;

import com.example.demo.dto.DashboardResponse;
import com.example.demo.dto.StudentDetailResponse;
import com.example.demo.dto.StudentSummaryResponse;
import com.example.demo.service.AdminService;
import com.example.demo.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端接口。配置 app.admin-token 后，需要请求头 X-Admin-Token。
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final StatisticsService statisticsService;

    @GetMapping("/students")
    public List<StudentSummaryResponse> listStudents() {
        return adminService.listStudents();
    }

    @GetMapping("/students/{username}")
    public StudentDetailResponse getStudent(@PathVariable String username) {
        return adminService.getStudent(username);
    }

    /**
     * 综合数据大屏（新增接口，受既有 X-Admin-Token 拦截器保护）。
     */
    @GetMapping("/dashboard")
    public DashboardResponse dashboard() {
        return statisticsService.dashboard();
    }
}
