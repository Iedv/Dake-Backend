package com.example.demo.service;

import com.example.demo.dto.DashboardResponse;
import com.example.demo.dto.LeaderboardEntry;
import com.example.demo.repository.ScoringExperimentRepository;
import com.example.demo.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 统计与排行榜：基于已有的评分实验数据（scoring_experiments）聚合，不新增数据表。
 */
@Service
@RequiredArgsConstructor
public class StatisticsService {

    public static final int MAX_LEADERBOARD_SIZE = 100;

    private final StudentRepository studentRepository;
    private final ScoringExperimentRepository scoringExperimentRepository;
    private final MonitorService monitorService;

    /**
     * 按“所有评分实验分数之和”降序排名，同分并列（1、1、3 规则）。
     */
    public List<LeaderboardEntry> leaderboard(int limit) {
        int capped = Math.max(1, Math.min(limit, MAX_LEADERBOARD_SIZE));

        List<ScoringExperimentRepository.StudentTotalScore> totals =
            scoringExperimentRepository.findTotalScores();

        List<LeaderboardEntry> entries = new ArrayList<>();
        int rank = 0;
        long lastScore = Long.MIN_VALUE;
        int index = 0;
        for (ScoringExperimentRepository.StudentTotalScore total : totals) {
            index++;
            long score = total.getTotalScore();
            if (score != lastScore) {
                rank = index;
                lastScore = score;
            }
            entries.add(new LeaderboardEntry(rank, total.getUsername(), score));
        }

        if (entries.size() <= capped) {
            return entries;
        }
        return new ArrayList<>(entries.subList(0, capped));
    }

    /**
     * 综合数据大屏：实时监控指标 + 数据库历史统计。
     */
    public DashboardResponse dashboard() {
        monitorService.cleanOfflineUsers();

        List<ScoringExperimentRepository.StudentTotalScore> totals =
            scoringExperimentRepository.findTotalScores();

        double averageScore = totals.isEmpty()
            ? 0.0
            : totals.stream()
                .mapToLong(ScoringExperimentRepository.StudentTotalScore::getTotalScore)
                .average()
                .orElse(0.0);

        String topStudent = totals.isEmpty()
            ? "暂无数据"
            : totals.get(0).getUsername() + " (" + totals.get(0).getTotalScore() + "分)";

        return new DashboardResponse(
            "success",
            monitorService.getOnlineCount(),
            monitorService.getTotalHeartbeats(),
            studentRepository.count(),
            averageScore,
            topStudent,
            monitorService.getErrorAlerts()
        );
    }
}
