package ember.server.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * OpenAI 兼容的翻译评分器。未配置 base-url 或 api-key 时不启用，由 {@link TranslationScoreService} 降级。
 */
@Component
public class LlmTranslationScorer {

    private static final Logger log = LoggerFactory.getLogger(LlmTranslationScorer.class);

    private final ObjectMapper objectMapper;
    private final RestClient client;
    private final String model;
    private final boolean enabled;

    public LlmTranslationScorer(ObjectMapper objectMapper,
                                @Value("${app.ai.base-url:}") String baseUrl,
                                @Value("${app.ai.api-key:}") String apiKey,
                                @Value("${app.ai.model:gpt-4o-mini}") String model,
                                @Value("${app.ai.timeout-seconds:20}") long timeoutSeconds) {
        this.objectMapper = objectMapper;
        this.model = model;
        this.enabled = !baseUrl.isBlank() && !apiKey.isBlank();
        this.client = RestClient.builder()
                .baseUrl(baseUrl.isBlank() ? "http://localhost" : baseUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .requestFactory(new org.springframework.http.client.SimpleClientHttpRequestFactory() {
                    {
                        setConnectTimeout((int) Duration.ofSeconds(timeoutSeconds).toMillis());
                        setReadTimeout((int) Duration.ofSeconds(timeoutSeconds).toMillis());
                    }
                })
                .build();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public TranslationScoreResponse score(String answer, String reference) {
        String prompt = """
                你是语言学习评分助手。请比较学生译文与参考译文的语义一致性，输出 JSON：
                {"score": 0-1 的小数, "passed": true/false, "feedback": "不超过 60 字的中文点评", "missingKeywords": ["遗漏的要点"]}
                参考译文：%s
                学生译文：%s
                """.formatted(reference, answer);

        Map<String, Object> body = Map.of(
                "model", model,
                "messages", List.of(Map.of("role", "user", "content", prompt)),
                "response_format", Map.of("type", "json_object"),
                "temperature", 0
        );
        String raw = client.post()
                .uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);
        try {
            JsonNode root = objectMapper.readTree(raw == null ? "{}" : raw);
            String content = root.path("choices").path(0).path("message").path("content").asString("{}");
            JsonNode parsed = objectMapper.readTree(content);
            double score = parsed.path("score").asDouble(0);
            boolean passed = parsed.path("passed").asBoolean(score >= 0.7);
            List<String> missing = new java.util.ArrayList<>();
            for (JsonNode node : parsed.path("missingKeywords")) {
                missing.add(node.asString(""));
            }
            return new TranslationScoreResponse(
                    Math.max(0, Math.min(1, score)),
                    passed,
                    "LLM",
                    parsed.path("feedback").asString(""),
                    missing
            );
        } catch (RuntimeException ex) {
            log.warn("大模型翻译评分解析失败，降级为本地相似度评分", ex);
            throw ex;
        }
    }
}
