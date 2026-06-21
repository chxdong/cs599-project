package com.cs599.legalassistant.service;

import com.cs599.legalassistant.dto.ArticleReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class DeepSeekFallbackService {
    private static final String GENERAL_FALLBACK_CONTEXT = "当前本地劳动法律知识库未命中明显相关法条，请在不确定时明确提示用户仅供一般参考。";

    private final ObjectMapper objectMapper;
    private final RestClient restClient;
    private final boolean enabled;
    private final String model;

    public DeepSeekFallbackService(
        ObjectMapper objectMapper,
        @Value("${app.deepseek.enabled:true}") boolean enabled,
        @Value("${app.deepseek.base-url:https://api.deepseek.com}") String baseUrl,
        @Value("${app.deepseek.model:deepseek-v4-flash}") String model,
        @Value("${app.deepseek.timeout-seconds:25}") long timeoutSeconds
    ) {
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.model = model;
        this.restClient = RestClient.builder()
            .baseUrl(baseUrl)
            .requestFactory(new org.springframework.http.client.SimpleClientHttpRequestFactory() {{
                setConnectTimeout(Duration.ofSeconds(timeoutSeconds));
                setReadTimeout(Duration.ofSeconds(timeoutSeconds));
            }})
            .build();
    }

    public boolean isAvailable() {
        String apiKey = resolveApiKey();
        return enabled && apiKey != null && !apiKey.isBlank();
    }

    public String answerWithFallback(String question, List<ArticleReference> references) {
        String context = references.isEmpty() ? GENERAL_FALLBACK_CONTEXT : buildReferenceContext(references);
        String systemPrompt = """
你是一名劳动法律咨询助手。
请优先结合给定的本地法条摘要回答。
如果本地法条不足以直接覆盖问题，请给出谨慎、简洁的补充说明，并明确这部分属于模型兜底解释，不构成正式法律意见。
回答请使用中文。
""";
        return requestCompletion(question, context, systemPrompt);
    }

    public String answerWithRag(String question, List<ArticleReference> references) {
        if (!isAvailable()) {
            return null;
        }
        if (references == null || references.isEmpty()) {
            return null;
        }

        String systemPrompt = """
你是一名面向普通用户的劳动法律问答助手。
你必须严格优先依据提供的本地法条摘要作答，不要脱离检索结果自由发挥。
请输出适合非法律专业用户阅读的中文答案，避免只罗列法条。
回答要求：
1. 先给出一段明确结论，直接回答“能不能、合不合法、建议怎么做”。
2. 再用通俗语言解释原因，说明公司或劳动者分别需要满足什么条件。
3. 引用 2 到 3 条最相关的法律依据，写成“依据：……”即可，不要大段照抄原文。
4. 如果信息不足，请明确指出还缺什么事实，例如是否在试用期、是否有书面通知、是否签订劳动合同、工作年限等。
5. 不要声称自己已经核实现实案件事实，不要给出过度确定的结论。
6. 不要输出“本地法条摘要如下”“检索命中如下”这类系统措辞。
""";
        return requestCompletion(question, buildReferenceContext(references), systemPrompt);
    }

    private String requestCompletion(String question, String context, String systemPrompt) {
        if (!isAvailable()) {
            return null;
        }

        try {
            Map<String, Object> payload = Map.of(
                "model", model,
                "messages", List.of(
                    Map.of(
                        "role", "system",
                        "content", systemPrompt
                    ),
                    Map.of(
                        "role", "user",
                        "content", "用户问题：" + question + "\n\n本地法条摘要：\n" + context
                    )
                ),
                "stream", false
            );

            String body = restClient.post()
                .uri("/chat/completions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + resolveApiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(String.class);

            if (body == null || body.isBlank()) {
                return null;
            }

            JsonNode root = objectMapper.readTree(body);
            JsonNode contentNode = root.path("choices").path(0).path("message").path("content");
            if (contentNode.isMissingNode() || contentNode.isNull()) {
                return null;
            }
            String content = contentNode.asText().trim();
            return content.isBlank() ? null : content;
        } catch (Exception exception) {
            return null;
        }
    }

    private String resolveApiKey() {
        String envKey = System.getenv("DEEPSEEK_API_KEY");
        if (envKey != null && !envKey.isBlank()) {
            return envKey.trim();
        }
        return null;
    }

    private String buildReferenceContext(List<ArticleReference> references) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < references.size(); i++) {
            ArticleReference reference = references.get(i);
            builder.append(i + 1)
                .append(". 《")
                .append(reference.lawName())
                .append("》")
                .append(reference.article())
                .append("：")
                .append(reference.excerpt())
                .append("\n");
        }
        return builder.toString().trim();
    }
}
