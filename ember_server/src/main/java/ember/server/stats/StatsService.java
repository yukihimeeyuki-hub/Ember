package ember.server.stats;

import ember.server.client.repository.AppUserRepository;
import ember.server.practice.repository.AnswerRecordRepository;
import ember.server.question.entity.QuestionStatus;
import ember.server.question.entity.QuestionType;
import ember.server.question.repository.QuestionRepository;
import ember.server.review.entity.ReviewState;
import ember.server.review.repository.ReviewScheduleRepository;
import ember.server.subject.repository.SubjectRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StatsService {

    private final SubjectRepository subjectRepository;
    private final QuestionRepository questionRepository;
    private final AnswerRecordRepository answerRecordRepository;
    private final AppUserRepository appUserRepository;
    private final ReviewScheduleRepository reviewScheduleRepository;

    public StatsService(SubjectRepository subjectRepository, QuestionRepository questionRepository,
                        AnswerRecordRepository answerRecordRepository, AppUserRepository appUserRepository,
                        ReviewScheduleRepository reviewScheduleRepository) {
        this.subjectRepository = subjectRepository;
        this.questionRepository = questionRepository;
        this.answerRecordRepository = answerRecordRepository;
        this.appUserRepository = appUserRepository;
        this.reviewScheduleRepository = reviewScheduleRepository;
    }

    @Transactional(readOnly = true)
    public StatsOverviewResponse overview() {
        long answerCount = answerRecordRepository.count();
        long correctCount = answerRecordRepository.countByCorrectTrue();
        double correctRate = answerCount == 0 ? 0 : round((double) correctCount / answerCount);

        Map<String, Long> typeDistribution = new LinkedHashMap<>();
        for (QuestionType type : QuestionType.values()) {
            typeDistribution.put(type.name(), 0L);
        }
        for (Object[] row : questionRepository.countGroupByType()) {
            typeDistribution.put(((QuestionType) row[0]).name(), ((Number) row[1]).longValue());
        }

        Map<String, Long> stateDistribution = new LinkedHashMap<>();
        for (ReviewState state : ReviewState.values()) {
            stateDistribution.put(state.name(), reviewScheduleRepository.countByState(state));
        }

        List<StatsOverviewResponse.TopQuestion> topQuestions = new ArrayList<>();
        for (Object[] row : answerRecordRepository.findMostAnsweredQuestions(PageRequest.of(0, 10))) {
            Long questionId = ((Number) row[0]).longValue();
            long total = ((Number) row[1]).longValue();
            long correct = ((Number) row[2]).longValue();
            String stem = questionRepository.findById(questionId)
                    .map(question -> question.getStem())
                    .orElse("");
            String plain = stem.replaceAll("(?s)<[^>]*>", "").trim();
            topQuestions.add(new StatsOverviewResponse.TopQuestion(
                    questionId,
                    plain.length() > 60 ? plain.substring(0, 60) + "…" : plain,
                    total,
                    correct,
                    total == 0 ? 0 : round((double) correct / total)
            ));
        }

        return new StatsOverviewResponse(
                subjectRepository.count(),
                questionRepository.count(),
                questionRepository.countByStatus(QuestionStatus.PUBLISHED),
                questionRepository.countByStatus(QuestionStatus.DRAFT),
                appUserRepository.count(),
                answerCount,
                correctCount,
                correctRate,
                answerRecordRepository.countDistinctUsers(),
                reviewScheduleRepository.count(),
                reviewScheduleRepository.countByNextReviewAtLessThanEqual(Instant.now()),
                typeDistribution,
                stateDistribution,
                topQuestions
        );
    }

    private double round(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }
}
