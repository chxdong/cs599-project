package com.cs599.legalassistant.dto;

public record WorkflowStepTrace(
    String state,
    String status,
    String summary
) {
}
