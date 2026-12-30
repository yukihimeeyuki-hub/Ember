package ember.server.recitation.web;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecitationSubmitRequest(
        @NotBlank(message = "请输入答案") @Size(max = 5000) String answer,
        RecitationDirection direction,
        @Min(0) Long durationMs
) {
}
