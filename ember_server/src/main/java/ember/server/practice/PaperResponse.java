package ember.server.practice;

import java.util.List;

public record PaperResponse(
        Long subjectId,
        Long categoryId,
        int requested,
        int actual,
        List<PaperQuestion> questions
) {
}
