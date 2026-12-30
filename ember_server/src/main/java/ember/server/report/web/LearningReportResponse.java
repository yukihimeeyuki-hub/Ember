package ember.server.report.web;

import ember.server.review.web.ReviewStatsResponse;

import java.time.Instant;
import java.util.List;

/**
 * 客户端学习报告：汇总指标、每日趋势、科目/题型分布、薄弱题目与复习概况。
 */
public record LearningReportResponse(
        Summary summary,
        List<DailyActivity> daily,
        List<SubjectStat> subjects,
        List<TypeStat> types,
        List<WeakQuestion> weakQuestions,
        ReviewStatsResponse review,
        Instant generatedAt
) {

    public record Summary(
            long totalAnswers,
            long correctAnswers,
            double accuracy,
            int studyDays,
            int currentStreakDays,
            long totalDurationMs,
            long averageDurationMs,
            long todayAnswers
    ) {
    }

    public record DailyActivity(
            String date,
            long answers,
            long correct,
            double accuracy,
            long durationMs
    ) {
    }

    public record SubjectStat(
            Long subjectId,
            String subjectName,
            long answers,
            long correct,
            double accuracy
    ) {
    }

    public record TypeStat(
            String type,
            long answers,
            long correct,
            double accuracy
    ) {
    }

    public record WeakQuestion(
            Long questionId,
            String stem,
            String type,
            String subjectName,
            long wrongCount,
            Instant lastWrongAt
    ) {
    }
}
