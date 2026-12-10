package com.example.demo.dto;

import java.util.List;

public record LeaderboardResponse(String status, List<LeaderboardEntry> data) {
}
