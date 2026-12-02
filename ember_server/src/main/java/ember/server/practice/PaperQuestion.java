package ember.server.practice;

import ember.server.question.entity.QuestionType;

import java.util.List;

/**
 * 组卷题目：选项已打乱且不包含正确答案标记，答案校验仍以 key 为准。
 */
public record PaperQuestion(
        Long questionId,
        Long subjectId,
        Long categoryId,
        QuestionType type,
        String stem,
        Integer difficulty,
        String language,
        List<PaperOption> options
) {

    public record PaperOption(String key, String content) {
    }
}
