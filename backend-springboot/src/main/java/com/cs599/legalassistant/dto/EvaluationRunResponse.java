package com.cs599.legalassistant.dto;

import java.util.List;

public record EvaluationRunResponse(
    int totalCases,
    int passedCases,
    double passRate,
    List<EvaluationCaseResult> results
) {
}
