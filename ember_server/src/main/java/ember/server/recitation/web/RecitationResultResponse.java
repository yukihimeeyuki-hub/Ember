package ember.server.recitation.web;

import java.time.Instant;
import java.util.List;

public record RecitationResultResponse(
        Long questionId,
        String questionType,
        boolean correct,
        double score,
        String judgedBy,
        String feedback,
        String expectedAnswer,
        List<String> missing,
        int quality,
        String state,
        Double easeFactor,
        Integer intervalDays,
        Double memoryStrength,
        Integer reviewCount,
        Instant nextReviewAt
) {
}
