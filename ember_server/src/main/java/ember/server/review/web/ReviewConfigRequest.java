package ember.server.review.web;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ReviewConfigRequest(
        @NotNull @Min(1) @Max(3650) Integer maxIntervalDays,
        @NotNull @Min(1) @Max(1000) Integer dailyLimit,
        @NotNull @DecimalMin("1.3") @DecimalMax("3.0") Double initialEase,
        @NotNull @Min(1) @Max(60) Integer initialIntervalDays
) {
}
