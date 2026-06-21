package com.cs599.legalassistant.controller;

import com.cs599.legalassistant.dto.ArticleSearchResponse;
import com.cs599.legalassistant.dto.ChatRequest;
import com.cs599.legalassistant.dto.ChatResponse;
import com.cs599.legalassistant.dto.EvaluationRunResponse;
import com.cs599.legalassistant.dto.HealthResponse;
import com.cs599.legalassistant.dto.MetricsSummaryResponse;
import com.cs599.legalassistant.dto.SuggestionResponse;
import com.cs599.legalassistant.dto.TraceResponse;
import com.cs599.legalassistant.service.EvaluationService;
import com.cs599.legalassistant.service.LegalKnowledgeService;
import com.cs599.legalassistant.service.SessionMemoryService;
import com.cs599.legalassistant.service.TraceStoreService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class LegalAssistantController {
    private final LegalKnowledgeService legalKnowledgeService;
    private final TraceStoreService traceStoreService;
    private final SessionMemoryService sessionMemoryService;
    private final EvaluationService evaluationService;

    public LegalAssistantController(
        LegalKnowledgeService legalKnowledgeService,
        TraceStoreService traceStoreService,
        SessionMemoryService sessionMemoryService,
        EvaluationService evaluationService
    ) {
        this.legalKnowledgeService = legalKnowledgeService;
        this.traceStoreService = traceStoreService;
        this.sessionMemoryService = sessionMemoryService;
        this.evaluationService = evaluationService;
    }

    @GetMapping("/health")
    public HealthResponse health() {
        return new HealthResponse("ok", legalKnowledgeService.count(), "springboot-rule-rag", legalKnowledgeService.getResolvedDataFile());
    }

    @GetMapping("/articles")
    public ArticleSearchResponse searchArticles(
        @RequestParam String query,
        @RequestParam(defaultValue = "5") int limit
    ) {
        int safeLimit = Math.max(1, Math.min(limit, 10));
        return new ArticleSearchResponse(query, legalKnowledgeService.search(query, safeLimit));
    }

    @GetMapping("/suggestions")
    public SuggestionResponse suggestions() {
        return new SuggestionResponse(legalKnowledgeService.defaultSuggestions());
    }

    @PostMapping("/chat")
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        return legalKnowledgeService.answer(request.getMessage(), request.getHistory(), request.getSessionId());
    }

    @GetMapping("/traces/{traceId}")
    public TraceResponse trace(@PathVariable String traceId) {
        TraceResponse trace = traceStoreService.getTrace(traceId);
        if (trace == null) {
            throw new TraceNotFoundException();
        }
        return trace;
    }

    @GetMapping("/metrics/summary")
    public MetricsSummaryResponse metricsSummary() {
        return traceStoreService.metricsSummary(sessionMemoryService.activeSessionCount());
    }

    @PostMapping("/evaluation/run")
    public EvaluationRunResponse runEvaluation() {
        return evaluationService.runDefaultEvaluation();
    }

    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.NOT_FOUND)
    private static class TraceNotFoundException extends RuntimeException {
    }
}
