package ember.server.question.web;

import ember.server.question.entity.QuestionStatus;
import ember.server.question.entity.QuestionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record QuestionRequest(
        @NotNull Long subjectId,
        Long categoryId,
        @NotNull QuestionType type,
        @NotBlank @Size(max = 50000) String stem,
        @Size(max = 50) List<@Valid QuestionOptionRequest> options,
        @Size(max = 20000) String answer,
        @Size(max = 50000) String analysis,
        @NotNull @Min(1) @Max(5) Integer difficulty,
        @NotBlank @Size(max = 16) String language,
        @NotNull QuestionStatus status
) {
}
