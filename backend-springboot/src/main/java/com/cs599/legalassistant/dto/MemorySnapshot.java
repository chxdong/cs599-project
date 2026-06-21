package com.cs599.legalassistant.dto;

import java.util.List;

public record MemorySnapshot(
    String sessionId,
    String summary,
    List<String> recentQuestions
) {
}
