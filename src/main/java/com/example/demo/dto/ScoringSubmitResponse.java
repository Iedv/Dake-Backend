package com.example.demo.dto;

public record ScoringSubmitResponse(String status, String message, int rank) {

    public static ScoringSubmitResponse success(String message, int rank) {
        return new ScoringSubmitResponse("success", message, rank);
    }
}
