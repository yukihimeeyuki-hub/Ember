package ember.server.practice;

import ember.server.practice.entity.AnswerRecord;

import java.time.Instant;
import java.util.List;

public record AnswerRecordResponse(
        Long id,
        Long questionId,
        String questionStem,
        String questionType,
        List<String> answers,
        boolean correct,
        Double score,
        String judgedBy,
        Long durationMs,
        Instant createdAt
) {
    public static AnswerRecordResponse of(AnswerRecord record, List<String> answers) {
        return new AnswerRecordResponse(
                record.getId(),
                record.getQuestion().getId(),
                record.getQuestion().getStem(),
                record.getQuestion().getType().name(),
                answers,
                record.isCorrect(),
                record.getScore(),
                record.getJudgedBy(),
                record.getDurationMs(),
                record.getCreatedAt()
        );
    }
}
