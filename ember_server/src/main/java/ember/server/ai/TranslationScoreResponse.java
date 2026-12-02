package ember.server.ai;

import java.util.List;

/**
 * 翻译评分结果。source 为评分来源：LLM / SIMILARITY。
 */
public record TranslationScoreResponse(
        double score,
        boolean passed,
        String source,
        String feedback,
        List<String> missingKeywords
) {
}
