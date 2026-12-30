package ember.server.recitation.web;

import java.time.Instant;

/**
 * 背诵卡片：front 为提示面，back 为答案面；vocab 拼写测试以 back 为目标答案。
 */
public record RecitationCardResponse(
        Long questionId,
        String questionType,
        RecitationDirection direction,
        String front,
        String back,
        String language,
        Integer difficulty,
        Long subjectId,
        String subjectName,
        String state,
        Integer intervalDays,
        Double memoryStrength,
        Integer reviewCount,
        Instant nextReviewAt
) {
}
