package com.cs599.legalassistant.service;

import com.cs599.legalassistant.dto.MemorySnapshot;
import com.cs599.legalassistant.dto.MetricsSummaryResponse;
import com.cs599.legalassistant.dto.ToolCallTrace;
import com.cs599.legalassistant.dto.TraceResponse;
import com.cs599.legalassistant.dto.WorkflowStepTrace;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class TraceStoreService {
    private static final int MAX_TRACE_COUNT = 200;

    private final Map<String, TraceResponse> traces = new ConcurrentHashMap<>();
    private final Deque<String> traceOrder = new ArrayDeque<>();
    private final AtomicLong totalChatRequests = new AtomicLong();
    private final AtomicLong totalToolCalls = new AtomicLong();

    public synchronized String saveTrace(
        String sessionId,
        MemorySnapshot memorySnapshot,
        List<WorkflowStepTrace> workflowSteps,
        List<ToolCallTrace> toolCalls,
        int referenceCount
    ) {
        String traceId = "trace-" + UUID.randomUUID();
        TraceResponse trace = new TraceResponse(
            traceId,
            sessionId,
            LocalDateTime.now(),
            memorySnapshot,
            workflowSteps,
            toolCalls,
            referenceCount
        );
        traces.put(traceId, trace);
        traceOrder.addLast(traceId);
        totalChatRequests.incrementAndGet();
        totalToolCalls.addAndGet(toolCalls.size());

        while (traceOrder.size() > MAX_TRACE_COUNT) {
            String expiredTraceId = traceOrder.removeFirst();
            traces.remove(expiredTraceId);
        }
        return traceId;
    }

    public TraceResponse getTrace(String traceId) {
        return traces.get(traceId);
    }

    public MetricsSummaryResponse metricsSummary(int activeSessions) {
        return new MetricsSummaryResponse(
            totalChatRequests.get(),
            totalToolCalls.get(),
            activeSessions,
            traces.size()
        );
    }
}
