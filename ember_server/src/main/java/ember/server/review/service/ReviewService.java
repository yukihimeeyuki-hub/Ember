package ember.server.review.service;

import ember.server.common.exception.ResourceNotFoundException;
import ember.server.question.entity.Question;
import ember.server.question.repository.QuestionRepository;
import ember.server.review.entity.ReviewLog;
import ember.server.review.entity.ReviewSchedule;
import ember.server.review.entity.ReviewState;
import ember.server.review.repository.ReviewLogRepository;
import ember.server.review.repository.ReviewScheduleRepository;
import ember.server.review.web.ReviewScheduleResponse;
import ember.server.review.web.ReviewStatsResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * 改进版 SM-2：质量档位 0-3 映射到 SM-2 的 0/3/4/5。
 */
@Service
public class ReviewService {

    /** 质量档位 0/1/2/3 → SM-2 q 0/3/4/5 */
    private static final int[] SM2_QUALITY = {0, 3, 4, 5};

    private final ReviewScheduleRepository scheduleRepository;
    private final ReviewLogRepository logRepository;
    private final QuestionRepository questionRepository;
    private final int maxIntervalDays;
    private final int dailyLimit;
    private final double initialEase;

    public ReviewService(ReviewScheduleRepository scheduleRepository, ReviewLogRepository logRepository,
                         QuestionRepository questionRepository,
                         @Value("${app.review.max-interval-days:180}") int maxIntervalDays,
                         @Value("${app.review.daily-limit:100}") int dailyLimit,
                         @Value("${app.review.initial-ease:2.5}") double initialEase) {
        this.scheduleRepository = scheduleRepository;
        this.logRepository = logRepository;
        this.questionRepository = questionRepository;
        this.maxIntervalDays = maxIntervalDays;
        this.dailyLimit = dailyLimit;
        this.initialEase = initialEase;
    }

    /** 首次接触题目时登记到复习队列，状态为 NEW。 */
    @Transactional
    public void registerIfAbsent(Long userId, Question question) {
        if (scheduleRepository.findByUserIdAndQuestion_Id(userId, question.getId()).isPresent()) {
            return;
        }
        ReviewSchedule schedule = new ReviewSchedule();
        schedule.setUserId(userId);
        schedule.setQuestion(question);
        schedule.setEaseFactor(initialEase);
        schedule.setNextReviewAt(Instant.now());
        scheduleRepository.save(schedule);
    }

    @Transactional
    public ReviewScheduleResponse review(Long userId, Long questionId, int quality) {
        ReviewSchedule schedule = scheduleRepository.findByUserIdAndQuestion_Id(userId, questionId)
                .orElseGet(() -> {
                    Question question = questionRepository.findById(questionId)
                            .orElseThrow(() -> new ResourceNotFoundException("题目不存在：" + questionId));
                    ReviewSchedule created = new ReviewSchedule();
                    created.setUserId(userId);
                    created.setQuestion(question);
                    created.setEaseFactor(initialEase);
                    return created;
                });

        int intervalBefore = schedule.getIntervalDays();
        ReviewState stateBefore = schedule.getState();
        applySm2(schedule, quality);

        schedule.setReviewCount(schedule.getReviewCount() + 1);
        ReviewSchedule saved = scheduleRepository.save(schedule);

        ReviewLog log = new ReviewLog();
        log.setUserId(userId);
        log.setQuestion(schedule.getQuestion());
        log.setQuality(quality);
        log.setIntervalBefore(intervalBefore);
        log.setIntervalAfter(saved.getIntervalDays());
        log.setStateBefore(stateBefore.name());
        log.setStateAfter(saved.getState().name());
        logRepository.save(log);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ReviewScheduleResponse> today(Long userId, Integer limit) {
        int size = limit == null ? dailyLimit : Math.min(Math.max(limit, 1), dailyLimit);
        return scheduleRepository
                .findByUserIdAndNextReviewAtLessThanEqualOrderByNextReviewAtAsc(
                        userId, Instant.now(), PageRequest.of(0, size))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ReviewStatsResponse stats(Long userId) {
        Instant now = Instant.now();
        long total = scheduleRepository.findAll().stream()
                .filter(schedule -> schedule.getUserId().equals(userId))
                .count();
        return new ReviewStatsResponse(
                total,
                scheduleRepository.countByUserIdAndNextReviewAtLessThanEqual(userId, now),
                scheduleRepository.countByUserIdAndState(userId, ReviewState.NEW),
                scheduleRepository.countByUserIdAndState(userId, ReviewState.LEARNING),
                scheduleRepository.countByUserIdAndState(userId, ReviewState.MATURE),
                scheduleRepository.countByUserIdAndState(userId, ReviewState.CRITICAL)
        );
    }

    private void applySm2(ReviewSchedule schedule, int quality) {
        int q = SM2_QUALITY[quality];
        boolean correct = quality > 0;

        if (!correct) {
            schedule.setRepetitions(0);
            schedule.setIntervalDays(1);
            schedule.setConsecutiveCorrect(0);
            schedule.setConsecutiveWrong(schedule.getConsecutiveWrong() + 1);
            schedule.setState(schedule.getConsecutiveWrong() >= 2 ? ReviewState.CRITICAL : ReviewState.LEARNING);
        } else {
            int repetitions = schedule.getRepetitions() + 1;
            schedule.setRepetitions(repetitions);
            schedule.setConsecutiveCorrect(schedule.getConsecutiveCorrect() + 1);
            schedule.setConsecutiveWrong(0);
            int interval = switch (repetitions) {
                case 1 -> 1;
                case 2 -> 3;
                default -> (int) Math.round(schedule.getIntervalDays() * schedule.getEaseFactor());
            };
            if (quality == 1) {
                interval = Math.max(1, (int) Math.round(interval * 0.6));
            }
            schedule.setIntervalDays(Math.min(interval, maxIntervalDays));
            if (schedule.getState() == ReviewState.NEW) {
                schedule.setState(ReviewState.LEARNING);
            }
            if (schedule.getConsecutiveCorrect() >= 3 && schedule.getIntervalDays() >= 21) {
                schedule.setState(ReviewState.MATURE);
            }
        }

        double ease = schedule.getEaseFactor() + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02));
        schedule.setEaseFactor(Math.min(3.0, Math.max(1.3, ease)));
        schedule.setMemoryStrength(Math.min(1.0, schedule.getIntervalDays() / 21.0));
        schedule.setNextReviewAt(Instant.now().plusSeconds((long) schedule.getIntervalDays() * 86400));
    }

    private ReviewScheduleResponse toResponse(ReviewSchedule schedule) {
        Question question = schedule.getQuestion();
        return new ReviewScheduleResponse(
                question.getId(),
                question.getStem(),
                question.getType().name(),
                question.getDifficulty(),
                schedule.getState(),
                schedule.getEaseFactor(),
                schedule.getIntervalDays(),
                schedule.getMemoryStrength(),
                schedule.getReviewCount(),
                schedule.getNextReviewAt()
        );
    }
}
