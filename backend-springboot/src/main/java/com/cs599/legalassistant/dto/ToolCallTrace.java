package com.cs599.legalassistant.dto;

public record ToolCallTrace(
    String toolName,
    String inputSummary,
    String outputSummary
) {
}
