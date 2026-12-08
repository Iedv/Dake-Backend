package com.example.demo.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse(String status, String message, String experimentState) {

    public static ApiResponse success(String message) {
        return new ApiResponse("success", message, null);
    }

    public static ApiResponse success(String message, String experimentState) {
        return new ApiResponse("success", message, experimentState);
    }

    public static ApiResponse error(String message) {
        return new ApiResponse("error", message, null);
    }
}
