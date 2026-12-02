package ember.server.practice;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record GradeRequest(
        @NotNull @Size(max = 100) List<@Size(max = 5000) String> answers
) {
}
