package com.cs599.legalassistant.service;

import com.cs599.legalassistant.dto.ArticleReference;
import com.cs599.legalassistant.dto.EvaluationCaseResult;
import com.cs599.legalassistant.dto.EvaluationRunResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class EvaluationService {
    private final LegalKnowledgeService legalKnowledgeService;

    public EvaluationService(LegalKnowledgeService legalKnowledgeService) {
        this.legalKnowledgeService = legalKnowledgeService;
    }

    public EvaluationRunResponse runDefaultEvaluation() {
        List<EvaluationCase> cases = List.of(
            new EvaluationCase("试用期被辞退，公司需要说明理由吗？", "试用期"),
            new EvaluationCase("公司拖欠工资，我可以怎么办？", "工资"),
            new EvaluationCase("休息日安排上班但不补休，应该如何支付加班费？", "加班"),
            new EvaluationCase("劳动者解除劳动合同，哪些情形可以拿到经济补偿？", "经济补偿")
        );

        List<EvaluationCaseResult> results = new ArrayList<>();
        int passed = 0;

        for (EvaluationCase evaluationCase : cases) {
            List<ArticleReference> references = legalKnowledgeService.search(evaluationCase.question(), 3);
            String topTitle = references.isEmpty() ? "" : references.get(0).title();
            boolean success = references.stream()
                .anyMatch(reference -> reference.title().contains(evaluationCase.expectedKeyword())
                    || reference.content().contains(evaluationCase.expectedKeyword()));
            if (success) {
                passed++;
            }
            results.add(new EvaluationCaseResult(
                evaluationCase.question(),
                evaluationCase.expectedKeyword(),
                success,
                topTitle
            ));
        }

        double passRate = cases.isEmpty() ? 0 : Math.round((passed * 10000.0) / cases.size()) / 100.0;
        return new EvaluationRunResponse(cases.size(), passed, passRate, results);
    }

    private record EvaluationCase(String question, String expectedKeyword) {
    }
}
