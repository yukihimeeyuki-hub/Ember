package ember.server.practice;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SubmitAnswerRequest(
        @NotNull Long questionId,
        @NotNull @Size(max = 100) List<@Size(max = 5000) String> answers,
        @Min(0) Long durationMs
) {
}
