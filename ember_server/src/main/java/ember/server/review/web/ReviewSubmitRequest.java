package ember.server.review.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ReviewSubmitRequest(
        /** 0 忘记 / 1 模糊 / 2 记得 / 3 简单 */
        @NotNull @Min(0) @Max(3) Integer quality
) {
}
