package com.cs599.legalassistant.dto;

public record MetricsSummaryResponse(
    long totalChatRequests,
    long totalToolCalls,
    int activeSessions,
    int retainedTraces
) {
}
