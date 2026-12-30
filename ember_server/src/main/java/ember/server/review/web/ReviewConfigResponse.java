package ember.server.review.web;

import java.time.Instant;

public record ReviewConfigResponse(
        int maxIntervalDays,
        int dailyLimit,
        double initialEase,
        int initialIntervalDays,
        Instant updatedAt
) {
}
