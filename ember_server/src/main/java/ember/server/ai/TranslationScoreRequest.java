package ember.server.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TranslationScoreRequest(
        Long questionId,
        @NotBlank(message = "请输入译文") @Size(max = 5000) String answer,
        @Size(max = 5000) String reference
) {
}
