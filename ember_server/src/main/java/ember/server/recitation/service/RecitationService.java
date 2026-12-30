package ember.server.recitation.service;

import ember.server.ai.TranslationScoreResponse;
import ember.server.ai.TranslationScoreService;
import ember.server.common.exception.BusinessException;
import ember.server.common.exception.ResourceNotFoundException;
import ember.server.practice.GradeResponse;
import ember.server.practice.GradingService;
import ember.server.practice.entity.AnswerRecord;
import ember.server.practice.repository.AnswerRecordRepository;
import ember.server.question.entity.Question;
import ember.server.question.entity.QuestionType;
import ember.server.question.repository.QuestionRepository;
import ember.server.recitation.web.RecitationCardResponse;
import ember.server.recitation.web.RecitationDirection;
import ember.server.recitation.web.RecitationResultResponse;
import ember.server.recitation.web.RecitationSubmitRequest;
import ember.server.review.entity.ReviewSchedule;
import ember.server.review.entity.ReviewState;
import ember.server.review.repository.ReviewScheduleRepository;
import ember.server.review.service.ReviewConfigService;
import ember.server.review.service.ReviewService;
import ember.server.review.web.ReviewScheduleResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 外语背诵队列：词汇翻转卡片 + 拼写测试，翻译题随机双向练习，结果联动 SRS。
 */
@Service
public class RecitationService {

    private static final Set<QuestionType> RECITATION_TYPES = Set.of(QuestionType.VOCAB, QuestionType.TRANSLATION);

    private final ReviewScheduleRepository scheduleRepository;
    private final QuestionRepository questionRepository;
    private final AnswerRecordRepository answerRecordRepository;
    private final ReviewService reviewService;
    private final ReviewConfigService configService;
    private final GradingService gradingService;
    private final TranslationScoreService translationScoreService;
    private final ObjectMapper objectMapper;

    public RecitationService(ReviewScheduleRepository scheduleRepository,
                             QuestionRepository questionRepository,
                             AnswerRecordRepository answerRecordRepository,
                             ReviewService reviewService,
                             ReviewConfigService configService,
                             GradingService gradingService,
                             TranslationScoreService translationScoreService,
                             ObjectMapper objectMapper) {
        this.scheduleRepository = scheduleRepository;
        this.questionRepository = questionRepository;
        this.answerRecordRepository = answerRecordRepository;
        this.reviewService = reviewService;
        this.configService = configService;
        this.gradingService = gradingService;
        this.translationScoreService = translationScoreService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<RecitationCardResponse> today(Long userId, Integer limit, Long subjectId) {
        int max = configService.current().dailyLimit();
        int size = limit == null ? max : Math.min(Math.max(limit, 1), max);
        Instant now = Instant.now();
        return scheduleRepository.findByUserIdOrderByNextReviewAtAsc(userId).stream()
                .filter(schedule -> schedule.getNextReviewAt() == null || !schedule.getNextReviewAt().isAfter(now))
                .filter(schedule -> {
                    Question question = schedule.getQuestion();
                    return question != null
                            && RECITATION_TYPES.contains(question.getType())
                            && (subjectId == null || question.getSubject().getId().equals(subjectId));
                })
                .limit(size)
                .map(schedule -> toCard(schedule.getQuestion(), schedule))
                .toList();
    }

    @Transactional
    public RecitationResultResponse submit(Long userId, Long questionId, RecitationSubmitRequest request) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("题目不存在：" + questionId));
        if (!RECITATION_TYPES.contains(question.getType())) {
            throw new BusinessException("仅词汇题与翻译题支持背诵提交");
        }
        return question.getType() == QuestionType.VOCAB
                ? submitVocab(userId, question, request)
                : submitTranslation(userId, question, request);
    }

    private RecitationResultResponse submitVocab(Long userId, Question question, RecitationSubmitRequest request) {
        GradeResponse grade = gradingService.grade(question, List.of(request.answer().trim()));
        int quality = grade.correct() ? 2 : 0;
        String feedback = grade.correct()
                ? "拼写完全正确"
                : "拼写错误，正确答案：" + plainText(question.getAnswer());
        recordAnswer(userId, question, request.answer(), grade.correct(), grade.score(), grade.judgedBy(),
                request.durationMs());
        ReviewScheduleResponse schedule = reviewService.review(userId, question.getId(), quality);
        return new RecitationResultResponse(
                question.getId(),
                question.getType().name(),
                grade.correct(),
                grade.score(),
                grade.judgedBy(),
                feedback,
                grade.expectedAnswer(),
                grade.missed(),
                quality,
                schedule.state().name(),
                schedule.easeFactor(),
                schedule.intervalDays(),
                schedule.memoryStrength(),
                schedule.reviewCount(),
                schedule.nextReviewAt()
        );
    }

    private RecitationResultResponse submitTranslation(Long userId, Question question,
                                                      RecitationSubmitRequest request) {
        RecitationDirection direction = request.direction() == null
                ? RecitationDirection.FORWARD
                : request.direction();
        String reference = direction == RecitationDirection.REVERSE
                ? plainText(question.getStem())
                : question.getAnswer();
        if (reference == null || reference.isBlank()) {
            reference = question.getAnswer();
        }
        if (reference == null || reference.isBlank()) {
            throw new BusinessException("题目缺少参考译文，无法评分");
        }
        TranslationScoreResponse score = translationScoreService.score(request.answer().trim(), reference);
        int quality = qualityForScore(score.score(), score.passed());
        recordAnswer(userId, question, request.answer(), score.passed(), score.score(), score.source(),
                request.durationMs());
        ReviewScheduleResponse schedule = reviewService.review(userId, question.getId(), quality);
        return new RecitationResultResponse(
                question.getId(),
                question.getType().name(),
                score.passed(),
                score.score(),
                score.source(),
                score.feedback(),
                reference,
                score.missingKeywords(),
                quality,
                schedule.state().name(),
                schedule.easeFactor(),
                schedule.intervalDays(),
                schedule.memoryStrength(),
                schedule.reviewCount(),
                schedule.nextReviewAt()
        );
    }

    private int qualityForScore(double score, boolean passed) {
        if (!passed) {
            return score >= 0.4 ? 1 : 0;
        }
        return score >= 0.9 ? 3 : 2;
    }

    private void recordAnswer(Long userId, Question question, String answer, boolean correct,
                              double score, String judgedBy, Long durationMs) {
        AnswerRecord record = new AnswerRecord();
        record.setUserId(userId);
        record.setQuestion(question);
        record.setAnswers(objectMapper.writeValueAsString(List.of(answer)));
        record.setCorrect(correct);
        record.setScore(score);
        record.setJudgedBy(judgedBy);
        record.setDurationMs(durationMs);
        answerRecordRepository.save(record);
    }

    private RecitationCardResponse toCard(Question question, ReviewSchedule schedule) {
        RecitationDirection direction = question.getType() == QuestionType.TRANSLATION
                ? (ThreadLocalRandom.current().nextBoolean() ? RecitationDirection.FORWARD : RecitationDirection.REVERSE)
                : RecitationDirection.FORWARD;
        String stem = plainText(question.getStem());
        String answer = plainText(question.getAnswer());
        String front = direction == RecitationDirection.FORWARD ? stem : answer;
        String back = direction == RecitationDirection.FORWARD ? answer : stem;
        return new RecitationCardResponse(
                question.getId(),
                question.getType().name(),
                direction,
                front,
                back,
                question.getLanguage(),
                question.getDifficulty(),
                question.getSubject().getId(),
                question.getSubject().getName(),
                schedule == null ? ReviewState.NEW.name() : schedule.getState().name(),
                schedule == null ? 0 : schedule.getIntervalDays(),
                schedule == null ? 0.0 : schedule.getMemoryStrength(),
                schedule == null ? 0 : schedule.getReviewCount(),
                schedule == null ? null : schedule.getNextReviewAt()
        );
    }

    private String plainText(String value) {
        if (value == null) {
            return "";
        }
        String text = value
                .replaceAll("(?is)<script\\b[^>]*>.*?</script>", "")
                .replaceAll("(?is)<style\\b[^>]*>.*?</style>", "")
                .replaceAll("(?s)<[^>]*>", " ")
                .replace("&nbsp;", " ")
                .replace("&#160;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'");
        return text.replaceAll("\\s+", " ").trim();
    }
}
