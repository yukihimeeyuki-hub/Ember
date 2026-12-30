package ember.server.practice;

import java.util.List;

/**
 * 判题结果。judgedBy: AUTO（客观题）/ KEYWORD（简答关键词）/ LLM 或 SIMILARITY（翻译评分）/ PENDING_LLM（待人工评分）。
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
