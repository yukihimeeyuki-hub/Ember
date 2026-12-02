package ember.server.review.web;

public record ReviewStatsResponse(
        long total,
        long dueCount,
        long newCount,
        long learningCount,
        long matureCount,
        long criticalCount
) {
}
