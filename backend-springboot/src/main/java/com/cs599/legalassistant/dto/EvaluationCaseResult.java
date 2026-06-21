package com.cs599.legalassistant.dto;

public record EvaluationCaseResult(
    String question,
    String expectedKeyword,
    boolean passed,
    String topReferenceTitle
) {
}
