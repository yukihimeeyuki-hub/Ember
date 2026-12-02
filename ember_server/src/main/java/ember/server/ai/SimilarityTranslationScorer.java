package ember.server.ai;

import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 本地降级评分：基于字符级相似度与关键词覆盖率，不依赖外部服务。
 * 大模型不可用或未配置时使用，结果标记 source=SIMILARITY 供人工复核。
 */
@Component
public class SimilarityTranslationScorer implements TranslationScorer {

    private static final double PASS_THRESHOLD = 0.7;

    @Override
    public TranslationScoreResponse score(String answer, String reference) {
        String normalizedAnswer = normalize(answer);
        String normalizedReference = normalize(reference);
        if (normalizedReference.isEmpty()) {
            return new TranslationScoreResponse(0, false, "SIMILARITY", "未提供参考译文，无法自动评分", List.of());
        }
        double similarity = diceCoefficient(normalizedAnswer, normalizedReference);
        List<String> missing = new ArrayList<>();
        for (String keyword : keywords(reference)) {
            if (!normalizedAnswer.contains(normalize(keyword))) {
                missing.add(keyword);
            }
        }
        double score = Math.round(similarity * 100.0) / 100.0;
        boolean passed = score >= PASS_THRESHOLD && missing.isEmpty();
        String feedback = passed
                ? "语义接近参考译文"
                : "与参考译文差异较大" + (missing.isEmpty() ? "" : "，缺少要素：" + String.join("、", missing));
        return new TranslationScoreResponse(score, passed, "SIMILARITY", feedback, missing);
    }

    private List<String> keywords(String reference) {
        Set<String> result = new LinkedHashSet<>();
        for (String token : reference.split("[\\s,，。.；;、!！?？]+")) {
            String trimmed = token.trim();
            if (trimmed.length() >= 2) {
                result.add(trimmed);
            }
        }
        return List.copyOf(result);
    }

    private String normalize(String value) {
        if (value == null) {
            return "";
        }
        return Normalizer.normalize(value, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT)
                .replaceAll("[\\s,，。.；;、!！?？]", "");
    }

    /** Dice 系数（二元组）衡量两段文本的字符级相似度。 */
    private double diceCoefficient(String left, String right) {
        if (left.isEmpty() || right.isEmpty()) {
            return 0;
        }
        if (left.equals(right)) {
            return 1;
        }
        List<String> leftBigrams = bigrams(left);
        List<String> rightBigrams = bigrams(right);
        if (leftBigrams.isEmpty() || rightBigrams.isEmpty()) {
            return 0;
        }
        int matches = 0;
        List<String> remaining = new ArrayList<>(rightBigrams);
        for (String bigram : leftBigrams) {
            if (remaining.remove(bigram)) {
                matches++;
            }
        }
        return 2.0 * matches / (leftBigrams.size() + rightBigrams.size());
    }

    private List<String> bigrams(String value) {
        List<String> result = new ArrayList<>();
        for (int i = 0; i < value.length() - 1; i++) {
            result.add(value.substring(i, i + 2));
        }
        if (result.isEmpty()) {
            result.add(value);
        }
        return result;
    }
}
