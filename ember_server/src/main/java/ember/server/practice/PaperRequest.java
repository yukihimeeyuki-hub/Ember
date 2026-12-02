package ember.server.practice;

import ember.server.question.entity.QuestionType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record PaperRequest(
        @NotNull Long subjectId,
        Long categoryId,
        List<QuestionType> types,
        @Min(1) @Max(5) Integer minDifficulty,
        @Min(1) @Max(5) Integer maxDifficulty,
        @Min(1) @Max(100) Integer count,
        Boolean shuffleOptions
) {
}
