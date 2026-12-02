package ember.server.practice;

import java.util.List;

/**
 * 判题结果。judgedBy: AUTO（客观题）/ KEYWORD（简答关键词）/ PENDING_LLM（翻译待评分）。
 */
public record GradeResponse(
        Long questionId,
        boolean correct,
        double score,
        String judgedBy,
        String expectedAnswer,
        List<String> matched,
        List<String> missed,
        String note
) {
}
