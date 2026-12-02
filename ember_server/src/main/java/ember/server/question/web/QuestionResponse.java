package ember.server.question.web;

import ember.server.question.entity.Question;
import ember.server.question.entity.QuestionStatus;
import ember.server.question.entity.QuestionType;

import java.time.Instant;
import java.util.List;

public record QuestionResponse(
        Long id,
        Long subjectId,
        String subjectName,
        Long categoryId,
        String categoryName,
        QuestionType type,
        String stem,
        List<QuestionOptionResponse> options,
        String answer,
        String analysis,
        Integer difficulty,
        String language,
        QuestionStatus status,
        Long createdBy,
        Instant createdAt,
        Instant updatedAt
) {
    public static QuestionResponse from(Question question) {
        return new QuestionResponse(
                question.getId(),
                question.getSubject().getId(),
                question.getSubject().getName(),
                question.getCategory() == null ? null : question.getCategory().getId(),
                question.getCategory() == null ? null : question.getCategory().getName(),
                question.getType(),
                question.getStem(),
                question.getOptions().stream().map(QuestionOptionResponse::from).toList(),
                question.getAnswer(),
                question.getAnalysis(),
                question.getDifficulty(),
                question.getLanguage(),
                question.getStatus(),
                question.getCreatedBy(),
                question.getCreatedAt(),
                question.getUpdatedAt()
        );
    }
}
