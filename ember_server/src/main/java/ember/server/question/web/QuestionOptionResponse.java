package ember.server.question.web;

import ember.server.question.entity.QuestionOption;

public record QuestionOptionResponse(String key, String content, boolean correct, Integer sortOrder) {
    public static QuestionOptionResponse from(QuestionOption option) {
        return new QuestionOptionResponse(option.getKey(), option.getContent(),
                option.isCorrect(), option.getSortOrder());
    }
}
