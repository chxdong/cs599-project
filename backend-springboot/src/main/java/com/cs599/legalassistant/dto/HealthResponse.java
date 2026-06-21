package com.cs599.legalassistant.dto;

public record HealthResponse(
    String status,
    int articles,
    String mode,
    String dataFile
) {
}
