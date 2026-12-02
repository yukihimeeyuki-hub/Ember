package ember.server.stats;

import java.util.List;
import java.util.Map;

public record StatsOverviewResponse(
        long subjectCount,
        long questionCount,
        long publishedQuestionCount,
        long draftQuestionCount,
        long studentCount,
        long answerCount,
        long correctAnswerCount,
        double correctRate,
        long activeStudentCount,
        long reviewTotal,
        long reviewDue,
        Map<String, Long> questionTypeDistribution,
        Map<String, Long> reviewStateDistribution,
        List<TopQuestion> topQuestions
) {

    public record TopQuestion(Long questionId, String stem, long answerCount, long correctCount, double correctRate) {
    }
}
