package com.cs599.legalassistant.dto;

import java.time.LocalDateTime;
import java.util.List;

public record TraceResponse(
    String traceId,
    String sessionId,
    LocalDateTime createdAt,
    MemorySnapshot memory,
    List<WorkflowStepTrace> workflowSteps,
    List<ToolCallTrace> toolCalls,
    int referenceCount
) {
}
