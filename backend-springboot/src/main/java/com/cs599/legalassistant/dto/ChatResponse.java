package com.cs599.legalassistant.dto;

import java.util.List;

public record ChatResponse(
    String answer,
    List<ArticleReference> references,
    int matchedCount,
    String mode,
    List<String> followUpQuestions,
    String sessionId,
    String traceId
) {
}
