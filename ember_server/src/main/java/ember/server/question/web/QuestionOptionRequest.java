package ember.server.question.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record QuestionOptionRequest(
        @NotBlank @Size(max = 16) String key,
        @NotBlank @Size(max = 10000) String content,
        boolean correct,
        Integer sortOrder
) {
}
