package ember.server.review.web;

import ember.server.review.entity.ReviewState;

import java.time.Instant;

public record ReviewScheduleResponse(
        Long questionId,
        String questionStem,
        String questionType,
        Integer difficulty,
        ReviewState state,
        Double easeFactor,
        Integer intervalDays,
        Double memoryStrength,
        Integer reviewCount,
        Instant nextReviewAt
) {
}
