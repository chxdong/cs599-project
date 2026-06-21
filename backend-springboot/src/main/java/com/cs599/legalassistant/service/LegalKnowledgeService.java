package com.cs599.legalassistant.service;

import com.cs599.legalassistant.dto.ArticleReference;
import com.cs599.legalassistant.dto.ChatMessage;
import com.cs599.legalassistant.dto.ChatResponse;
import com.cs599.legalassistant.dto.MemorySnapshot;
import com.cs599.legalassistant.dto.ToolCallTrace;
import com.cs599.legalassistant.dto.WorkflowStepTrace;
import com.cs599.legalassistant.model.LegalArticle;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class LegalKnowledgeService {
    private static final Pattern TOKEN_PATTERN = Pattern.compile("[A-Za-z0-9_]+|[\\u4e00-\\u9fff]{2,}");
    private static final String MODE = "springboot-rag";
    private static final String RULE_MODE = "springboot-rule-rag";
    private static final String DEEPSEEK_RAG_MODE = "springboot-deepseek-rag";
    private static final List<String> LEGAL_KEYWORDS = List.of(
        "劳动", "工资", "加班", "赔偿", "补偿", "辞退", "试用期", "工伤", "社保", "合同", "仲裁", "离职", "用人单位"
    );
    private static final List<String> DEFAULT_SUGGESTIONS = List.of(
        "试用期被辞退，公司需要说明理由吗？",
        "公司拖欠工资，我可以怎么办？",
        "休息日安排上班但不补休，应该如何支付加班费？",
        "劳动者解除劳动合同，哪些情形可以拿到经济补偿？"
    );

    @Value("${app.data-file}")
    private String dataFile;

    @Value("${app.min-score-threshold:0.32}")
    private double minScoreThreshold;

    private final SessionMemoryService sessionMemoryService;
    private final TraceStoreService traceStoreService;
    private final DeepSeekFallbackService deepSeekFallbackService;

    private List<LegalArticle> articles = List.of();
    private String resolvedDataFile = "";

    public LegalKnowledgeService(
        SessionMemoryService sessionMemoryService,
        TraceStoreService traceStoreService,
        DeepSeekFallbackService deepSeekFallbackService
    ) {
        this.sessionMemoryService = sessionMemoryService;
        this.traceStoreService = traceStoreService;
        this.deepSeekFallbackService = deepSeekFallbackService;
    }

    @PostConstruct
    public void init() throws IOException {
        Path resolvedPath = resolveDataFilePath(dataFile);
        this.resolvedDataFile = resolvedPath.toString();
        this.articles = loadArticles(resolvedPath);
    }

    public int count() {
        return articles.size();
    }

    public String getResolvedDataFile() {
        return resolvedDataFile;
    }

    public List<String> defaultSuggestions() {
        return DEFAULT_SUGGESTIONS;
    }

    public List<ArticleReference> search(String query, int limit) {
        String normalized = query == null ? "" : query.trim();
        if (normalized.isEmpty()) {
            return List.of();
        }

        Set<String> queryTokens = tokenize(normalized);
        List<ScoredArticle> scoredArticles = new ArrayList<>();
        for (LegalArticle article : articles) {
            double score = scoreArticle(normalized, queryTokens, article.searchText());
            if (score > 0) {
                scoredArticles.add(new ScoredArticle(article, score));
            }
        }

        scoredArticles.sort((left, right) -> Double.compare(right.score(), left.score()));
        if (scoredArticles.isEmpty()) {
            return List.of();
        }

        double maxScore = scoredArticles.get(0).score();
        List<ArticleReference> references = new ArrayList<>();
        for (int i = 0; i < Math.min(limit, scoredArticles.size()); i++) {
            ScoredArticle item = scoredArticles.get(i);
            double normalizedScore = maxScore == 0 ? 0 : round(item.score() / maxScore);
            if (normalizedScore < minScoreThreshold) {
                continue;
            }
            references.add(new ArticleReference(
                item.article().title(),
                item.article().content(),
                item.article().lawName(),
                item.article().article(),
                item.article().sourceFile(),
                normalizedScore,
                excerpt(item.article().content(), 120)
            ));
        }
        return references;
    }

    public ChatResponse answer(String question, List<ChatMessage> history, String sessionId) {
        String normalizedQuestion = question == null ? "" : question.trim();
        String resolvedSessionId = resolveSessionId(sessionId);
        String responseMode = MODE;
        List<WorkflowStepTrace> workflowSteps = new ArrayList<>();
        List<ToolCallTrace> toolCalls = new ArrayList<>();

        workflowSteps.add(new WorkflowStepTrace("RECEIVE_QUESTION", "completed", "接收到用户问题并进入工作流。"));
        MemorySnapshot memoryBefore = sessionMemoryService.getSnapshot(resolvedSessionId);
        workflowSteps.add(new WorkflowStepTrace("LOAD_MEMORY", "completed", memoryBefore.summary()));

        String effectiveQuestion = enrichQuestionWithHistory(normalizedQuestion, history);
        workflowSteps.add(new WorkflowStepTrace("REWRITE_QUESTION", "completed", "已结合对话窗口记忆补全检索问题。"));

        boolean laborLawQuestion = looksLikeLaborLawQuestion(effectiveQuestion);
        toolCalls.add(new ToolCallTrace(
            "domain_scope_checker",
            "question=" + excerpt(effectiveQuestion, 48),
            laborLawQuestion ? "命中劳动法范围" : "未命中劳动法范围"
        ));
        workflowSteps.add(new WorkflowStepTrace("DOMAIN_CHECK", "completed", laborLawQuestion ? "当前问题属于劳动法咨询范围。" : "当前问题不属于劳动法咨询范围。"));

        if (!laborLawQuestion) {
            MemorySnapshot memoryAfter = sessionMemoryService.appendUserQuestion(resolvedSessionId, normalizedQuestion);
            workflowSteps.add(new WorkflowStepTrace("UPDATE_MEMORY", "completed", "已写入当前会话记忆。"));
            workflowSteps.add(new WorkflowStepTrace("COMPLETE", "completed", "工作流执行结束并返回响应。"));
            String traceId = traceStoreService.saveTrace(resolvedSessionId, memoryAfter, workflowSteps, toolCalls, 0);
            return new ChatResponse(
                "我当前专注于劳动法律问题检索。请把问题尽量描述成劳动法场景，例如“试用期辞退是否合法”“拖欠工资怎么办”“离职补偿怎么算”。",
                List.of(),
                0,
                responseMode,
                DEFAULT_SUGGESTIONS,
                resolvedSessionId,
                traceId
            );
        }

        List<ArticleReference> references = search(effectiveQuestion, 3);
        toolCalls.add(new ToolCallTrace(
            "article_search_tool",
            "query=" + excerpt(effectiveQuestion, 64),
            "返回 " + references.size() + " 条法条依据"
        ));
        workflowSteps.add(new WorkflowStepTrace("RETRIEVE_ARTICLES", "completed", "已完成法条检索与低分过滤。"));

        if (references.isEmpty()) {
            String fallbackAnswer = deepSeekFallbackService.answerWithFallback(normalizedQuestion, List.of());
            if (fallbackAnswer != null) {
                toolCalls.add(new ToolCallTrace(
                    "deepseek_fallback_tool",
                    "question=" + excerpt(normalizedQuestion, 64),
                    "已触发 DeepSeek 兜底回答"
                ));
                workflowSteps.add(new WorkflowStepTrace("LLM_FALLBACK", "completed", "本地知识库未命中，已调用 DeepSeek 兜底。"));
                MemorySnapshot memoryAfter = sessionMemoryService.appendUserQuestion(resolvedSessionId, normalizedQuestion);
                workflowSteps.add(new WorkflowStepTrace("UPDATE_MEMORY", "completed", "已写入当前会话记忆。"));
                workflowSteps.add(new WorkflowStepTrace("COMPLETE", "completed", "工作流执行结束并返回响应。"));
                String traceId = traceStoreService.saveTrace(resolvedSessionId, memoryAfter, workflowSteps, toolCalls, 0);
                return new ChatResponse(
                    fallbackAnswer + "\n\n说明：以上回答由 DeepSeek 模型兜底生成，请结合正式法条进一步核实。",
                    List.of(),
                    0,
                    responseMode,
                    DEFAULT_SUGGESTIONS,
                    resolvedSessionId,
                    traceId
                );
            }
            MemorySnapshot memoryAfter = sessionMemoryService.appendUserQuestion(resolvedSessionId, normalizedQuestion);
            workflowSteps.add(new WorkflowStepTrace("UPDATE_MEMORY", "completed", "已写入当前会话记忆。"));
            workflowSteps.add(new WorkflowStepTrace("COMPLETE", "completed", "工作流执行结束并返回响应。"));
            String traceId = traceStoreService.saveTrace(resolvedSessionId, memoryAfter, workflowSteps, toolCalls, 0);
            return new ChatResponse(
                "我暂时没有在当前劳动法律知识库中检索到足够相关的法条。请补充更具体的劳动法场景，例如试用期辞退、拖欠工资、加班费、解除劳动合同或经济补偿。",
                List.of(),
                0,
                responseMode,
                DEFAULT_SUGGESTIONS,
                resolvedSessionId,
                traceId
            );
        }

        String answer = null;
        if (deepSeekFallbackService.isAvailable()) {
            answer = deepSeekFallbackService.answerWithRag(normalizedQuestion, references);
            if (answer != null) {
                responseMode = DEEPSEEK_RAG_MODE;
                toolCalls.add(new ToolCallTrace(
                    "deepseek_rag_tool",
                    "question=" + excerpt(normalizedQuestion, 64) + ", references=" + references.size(),
                    "已基于检索法条生成面向普通用户的解释型答案"
                ));
                workflowSteps.add(new WorkflowStepTrace("GENERATE_RAG_ANSWER", "completed", "已调用 DeepSeek 基于检索法条生成通俗化回答。"));
            }
        }
        if (answer == null) {
            answer = composeAnswer(normalizedQuestion, effectiveQuestion, references);
            responseMode = RULE_MODE;
            workflowSteps.add(new WorkflowStepTrace("SYNTHESIZE_ANSWER", "completed", "DeepSeek 不可用，已回退到本地规则回答。"));
        }

        List<String> followUps = buildFollowUpQuestions(references);
        toolCalls.add(new ToolCallTrace(
            "follow_up_generator_tool",
            "references=" + references.size(),
            "生成 " + followUps.size() + " 条追问建议"
        ));

        MemorySnapshot memoryAfter = sessionMemoryService.appendUserQuestion(resolvedSessionId, normalizedQuestion);
        workflowSteps.add(new WorkflowStepTrace("UPDATE_MEMORY", "completed", "已写入当前会话记忆。"));
        workflowSteps.add(new WorkflowStepTrace("COMPLETE", "completed", "工作流执行结束并返回响应。"));
        String traceId = traceStoreService.saveTrace(resolvedSessionId, memoryAfter, workflowSteps, toolCalls, references.size());

        return new ChatResponse(answer, references, references.size(), responseMode, followUps, resolvedSessionId, traceId);
    }

    private String composeAnswer(String originalQuestion, String effectiveQuestion, List<ArticleReference> references) {
        String topic = originalQuestion.isBlank() ? effectiveQuestion : originalQuestion;
        StringBuilder builder = new StringBuilder();
        builder.append("结论：根据当前劳动法律知识库，关于“")
            .append(topic)
            .append("”，可以优先从以下法条理解。\n");

        builder.append("法律依据：\n");
        for (int i = 0; i < references.size(); i++) {
            ArticleReference reference = references.get(i);
            builder.append(i + 1)
                .append(". 《")
                .append(reference.lawName())
                .append("》")
                .append(reference.article())
                .append("：")
                .append(excerpt(reference.content(), 92))
                .append("\n");
        }

        builder.append("使用建议：你可以继续补充劳动关系类型、入职时间、是否签合同、是否在试用期、是否有工资流水或辞退通知，我可以据此继续帮你缩小适用条文范围。");
        return builder.toString().trim();
    }

    private String enrichQuestionWithHistory(String question, List<ChatMessage> history) {
        if (question.isBlank()) {
            return question;
        }
        if (history == null || history.isEmpty()) {
            return question;
        }
        if (question.length() >= 10 && looksLikeLaborLawQuestion(question)) {
            return question;
        }

        List<String> recentUserMessages = new ArrayList<>();
        for (int i = history.size() - 1; i >= 0 && recentUserMessages.size() < 2; i--) {
            ChatMessage message = history.get(i);
            if (message != null && "user".equalsIgnoreCase(message.role()) && message.content() != null && !message.content().isBlank()) {
                recentUserMessages.add(message.content().trim());
            }
        }
        Collections.reverse(recentUserMessages);
        if (recentUserMessages.isEmpty()) {
            return question;
        }
        return String.join("；", recentUserMessages) + "；当前追问：" + question;
    }

    private boolean looksLikeLaborLawQuestion(String text) {
        String normalized = text == null ? "" : text.trim();
        if (normalized.isBlank()) {
            return false;
        }
        return LEGAL_KEYWORDS.stream().anyMatch(normalized::contains);
    }

    private String resolveSessionId(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return "session-" + UUID.randomUUID();
        }
        return sessionId.trim();
    }

    private List<String> buildFollowUpQuestions(List<ArticleReference> references) {
        if (references.isEmpty()) {
            return DEFAULT_SUGGESTIONS;
        }
        LinkedHashSet<String> followUps = new LinkedHashSet<>();
        followUps.add("如果你愿意，可以继续补充是否签订劳动合同。");
        followUps.add("如果问题涉及解除劳动关系，可以继续说明是否处于试用期。");
        for (ArticleReference reference : references) {
            if (reference.content().contains("经济补偿")) {
                followUps.add("你可以继续说明工作年限和离职原因，我可以帮你定位补偿条文。");
            }
            if (reference.content().contains("工资")) {
                followUps.add("你可以继续说明是否存在工资流水、考勤记录或欠薪通知。");
            }
            if (reference.content().contains("试用期")) {
                followUps.add("你可以继续说明是否在试用期内，以及公司是否书面说明辞退理由。");
            }
        }
        return new ArrayList<>(followUps).subList(0, Math.min(3, followUps.size()));
    }

    private Path resolveDataFilePath(String configuredPath) {
        List<Path> candidates = List.of(
            Path.of(configuredPath),
            Path.of("").toAbsolutePath().resolve(configuredPath),
            Path.of("").toAbsolutePath().resolve("..").resolve("data").resolve("articles.tsv"),
            Path.of("").toAbsolutePath().resolve("data").resolve("articles.tsv")
        );

        for (Path candidate : candidates) {
            Path normalized = candidate.normalize();
            if (Files.exists(normalized)) {
                return normalized;
            }
        }
        throw new IllegalStateException("未找到法律条文数据文件: " + configuredPath);
    }

    private List<LegalArticle> loadArticles(Path path) throws IOException {
        List<LegalArticle> loaded = new ArrayList<>();
        for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
            if (line.isBlank()) {
                continue;
            }

            String[] parts = line.split("\\t", 2);
            if (parts.length < 2) {
                continue;
            }

            String title = parts[0].trim();
            String content = parts[1].replace("<br>", "\n").trim();
            String[] titleParts = title.split(" ", 2);
            String lawName = titleParts.length > 0 ? titleParts[0] : title;
            String article = titleParts.length > 1 ? titleParts[1] : "未分条";
            loaded.add(new LegalArticle(
                title,
                content,
                lawName,
                article,
                "articles.tsv",
                title + "\n" + content
            ));
        }
        return loaded;
    }

    private Set<String> tokenize(String text) {
        Set<String> tokens = new LinkedHashSet<>();
        Matcher matcher = TOKEN_PATTERN.matcher(text.toLowerCase(Locale.ROOT));
        while (matcher.find()) {
            String token = matcher.group();
            if (token.length() < 2) {
                continue;
            }
            tokens.add(token);
            if (token.codePoints().allMatch(codePoint -> codePoint >= 0x4e00 && codePoint <= 0x9fff)) {
                addChineseSubstrings(token, tokens, 2);
                addChineseSubstrings(token, tokens, 3);
            }
        }
        return tokens;
    }

    private void addChineseSubstrings(String token, Set<String> tokens, int size) {
        if (token.length() < size) {
            return;
        }
        for (int i = 0; i <= token.length() - size; i++) {
            tokens.add(token.substring(i, i + size));
        }
    }

    private double scoreArticle(String query, Set<String> queryTokens, String searchText) {
        String haystack = searchText.toLowerCase(Locale.ROOT);
        String normalizedQuery = query.toLowerCase(Locale.ROOT);
        double score = 0.0;

        for (String token : queryTokens) {
            if (haystack.contains(token)) {
                score += 1.0 + Math.min(token.length(), 8) * 0.18;
            }
        }

        if (haystack.contains(normalizedQuery)) {
            score += 6.0;
        }

        int lineBreak = haystack.indexOf('\n');
        String title = lineBreak >= 0 ? haystack.substring(0, lineBreak) : haystack;
        String body = lineBreak >= 0 ? haystack.substring(lineBreak + 1) : "";
        String bodyPreview = body.substring(0, Math.min(180, body.length()));

        for (String token : queryTokens) {
            if (title.contains(token)) {
                score += 1.2;
            }
            if (bodyPreview.contains(token)) {
                score += 0.5;
            }
        }

        return score * (Math.log(haystack.length() + 20) / Math.log(50));
    }

    private String excerpt(String content, int limit) {
        String compact = content.replaceAll("\\s+", " ").trim();
        if (compact.length() <= limit) {
            return compact;
        }
        return compact.substring(0, limit).trim() + "...";
    }

    private double round(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }

    private record ScoredArticle(LegalArticle article, double score) {
    }
}
