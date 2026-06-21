package com.cs599.legalassistant.dto;

public record ArticleReference(
    String title,
    String content,
    String lawName,
    String article,
    String sourceFile,
    double score,
    String excerpt
) {
}
