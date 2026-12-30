package ember.server.stats;

import ember.server.client.repository.AppUserRepository;
import ember.server.practice.repository.AnswerRecordRepository;
import ember.server.question.entity.QuestionStatus;
import ember.server.question.entity.QuestionType;
import ember.server.question.repository.QuestionRepository;
import ember.server.review.entity.ReviewState;
import ember.server.review.repository.ReviewScheduleRepository;
import ember.server.security.AdminPrincipal;
import ember.server.subject.repository.SubjectRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
    public StatsOverviewResponse overview(AdminPrincipal principal) {
        if (!principal.isSuperAdmin()) {
            return scopedOverview(principal.subjectIds());
        }
        long answerCount = answerRecordRepository.count();
        long correctCount = answerRecordRepository.countByCorrectTrue();
        double correctRate = answerCount == 0 ? 0 : round((double) correctCount / answerCount);

        Map<String, Long> typeDistribution = emptyTypeDistribution();
        for (Object[] row : questionRepository.countGroupByType()) {
            typeDistribution.put(((QuestionType) row[0]).name(), ((Number) row[1]).longValue());
        }

        Map<String, Long> stateDistribution = new LinkedHashMap<>();
        for (ReviewState state : ReviewState.values()) {
            stateDistribution.put(state.name(), reviewScheduleRepository.countByState(state));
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
                buildTopQuestions(answerRecordRepository.findMostAnsweredQuestions(PageRequest.of(0, 10)))
        );
    }

    private StatsOverviewResponse scopedOverview(Set<Long> subjectIds) {
        Map<String, Long> typeDistribution = emptyTypeDistribution();
        Map<String, Long> stateDistribution = emptyStateDistribution();
        if (subjectIds.isEmpty()) {
            return new StatsOverviewResponse(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
                    typeDistribution, stateDistribution, List.of());
        }
        long answerCount = answerRecordRepository.countByQuestion_Subject_IdIn(subjectIds);
        long correctCount = answerRecordRepository.countByQuestion_Subject_IdInAndCorrectTrue(subjectIds);
        double correctRate = answerCount == 0 ? 0 : round((double) correctCount / answerCount);
        for (Object[] row : questionRepository.countGroupByTypeForSubjects(subjectIds)) {
            typeDistribution.put(((QuestionType) row[0]).name(), ((Number) row[1]).longValue());
        }
        for (ReviewState state : ReviewState.values()) {
            stateDistribution.put(state.name(),
                    reviewScheduleRepository.countByQuestion_Subject_IdInAndState(subjectIds, state));
        }
        long activeStudents = answerRecordRepository.countDistinctUsersBySubjectIds(subjectIds);
        return new StatsOverviewResponse(
                subjectRepository.countByIdIn(subjectIds),
                questionRepository.countBySubject_IdIn(subjectIds),
                questionRepository.countBySubject_IdInAndStatus(subjectIds, QuestionStatus.PUBLISHED),
                questionRepository.countBySubject_IdInAndStatus(subjectIds, QuestionStatus.DRAFT),
                activeStudents,
                answerCount,
                correctCount,
                correctRate,
                activeStudents,
                reviewScheduleRepository.countByQuestion_Subject_IdIn(subjectIds),
                reviewScheduleRepository.countByQuestion_Subject_IdInAndNextReviewAtLessThanEqual(
                        subjectIds, Instant.now()),
                typeDistribution,
                stateDistribution,
                buildTopQuestions(answerRecordRepository.findMostAnsweredQuestionsBySubjectIds(
                        subjectIds, PageRequest.of(0, 10)))
        );
    }

    private Map<String, Long> emptyTypeDistribution() {
        Map<String, Long> typeDistribution = new LinkedHashMap<>();
        for (QuestionType type : QuestionType.values()) {
            typeDistribution.put(type.name(), 0L);
        }
        return typeDistribution;
    }

    private Map<String, Long> emptyStateDistribution() {
        Map<String, Long> stateDistribution = new LinkedHashMap<>();
        for (ReviewState state : ReviewState.values()) {
            stateDistribution.put(state.name(), 0L);
        }
        return stateDistribution;
    }

    private List<StatsOverviewResponse.TopQuestion> buildTopQuestions(List<Object[]> rows) {
        List<StatsOverviewResponse.TopQuestion> topQuestions = new ArrayList<>();
        for (Object[] row : rows) {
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
        return topQuestions;
    }

    private double round(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }
}
