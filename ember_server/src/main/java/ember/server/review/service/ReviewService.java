package ember.server.review.service;

import ember.server.common.exception.ResourceNotFoundException;
import ember.server.question.entity.Question;
import ember.server.question.repository.QuestionRepository;
import ember.server.review.entity.ReviewLog;
import ember.server.review.entity.ReviewMode;
import ember.server.review.entity.ReviewSchedule;
import ember.server.review.entity.ReviewState;
import ember.server.review.repository.ReviewLogRepository;
import ember.server.review.repository.ReviewScheduleRepository;
import ember.server.review.service.ReviewConfigService.ReviewSettings;
import ember.server.review.web.ReviewScheduleResponse;
import ember.server.review.web.ReviewStatsResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * 改进版 SM-2：质量档位 0-3 映射到 SM-2 的 0/3/4/5。
 */
@Service
public class ReviewService {

    /** 质量档位 0/1/2/3 → SM-2 q 0/3/4/5 */
    private static final int[] SM2_QUALITY = {0, 3, 4, 5};
    private static final Duration SPRINT_WINDOW = Duration.ofDays(7);

    private final ReviewScheduleRepository scheduleRepository;
    private final ReviewLogRepository logRepository;
    private final QuestionRepository questionRepository;
    private final ReviewConfigService configService;

    public ReviewService(ReviewScheduleRepository scheduleRepository, ReviewLogRepository logRepository,
                         QuestionRepository questionRepository, ReviewConfigService configService) {
        this.scheduleRepository = scheduleRepository;
        this.logRepository = logRepository;
        this.questionRepository = questionRepository;
        this.configService = configService;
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
        schedule.setEaseFactor(configService.current().initialEase());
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
                    created.setEaseFactor(configService.current().initialEase());
                    return created;
                });

        int intervalBefore = schedule.getIntervalDays();
        ReviewState stateBefore = schedule.getState();
        applySm2(schedule, quality, configService.current());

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

    @Transactional
    public List<ReviewScheduleResponse> today(Long userId, Integer limit, ReviewMode mode) {
        ReviewSettings settings = configService.current();
        int size = limit == null
                ? settings.dailyLimit()
                : Math.min(Math.max(limit, 1), settings.dailyLimit());
        Instant now = Instant.now();
        List<ReviewSchedule> schedules = switch (mode) {
            case DUE -> scheduleRepository.findByUserIdAndNextReviewAtLessThanEqualOrderByNextReviewAtAsc(
                    userId, now, PageRequest.of(0, size));
            case SPRINT -> scheduleRepository.findByUserIdAndNextReviewAtLessThanEqualOrderByNextReviewAtAsc(
                    userId, now.plus(SPRINT_WINDOW), PageRequest.of(0, size));
            case WRONG -> scheduleRepository.findByUserIdOrderByNextReviewAtAsc(userId).stream()
                    .filter(schedule -> schedule.getState() == ReviewState.CRITICAL
                            || schedule.getConsecutiveWrong() > 0)
                    .limit(size)
                    .toList();
        };
        return schedules.stream()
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

    private void applySm2(ReviewSchedule schedule, int quality, ReviewSettings settings) {
        int q = SM2_QUALITY[quality];
        boolean correct = quality > 0;

        if (!correct) {
            schedule.setRepetitions(0);
            schedule.setIntervalDays(1);
            schedule.setConsecutiveCorrect(0);
            schedule.setConsecutiveWrong(schedule.getConsecutiveWrong() + 1);
            schedule.setState(schedule.getConsecutiveWrong() >= 2 ? ReviewState.CRITICAL : ReviewState.LEARNING);
            // 答错主动降低记忆强度，避免状态回退时记忆强度反而上升
            schedule.setMemoryStrength(Math.max(0.0,
                    Math.min(schedule.getMemoryStrength() * 0.5, 1.0 / 21.0)));
        } else {
            int repetitions = schedule.getRepetitions() + 1;
            schedule.setRepetitions(repetitions);
            schedule.setConsecutiveCorrect(schedule.getConsecutiveCorrect() + 1);
            schedule.setConsecutiveWrong(0);
            int interval = switch (repetitions) {
                case 1 -> settings.initialIntervalDays();
                case 2 -> Math.max(3, settings.initialIntervalDays() * 3);
                default -> (int) Math.round(schedule.getIntervalDays() * schedule.getEaseFactor());
            };
            if (quality == 1) {
                interval = Math.max(1, (int) Math.round(interval * 0.6));
            }
            schedule.setIntervalDays(Math.min(interval, settings.maxIntervalDays()));
            if (schedule.getState() == ReviewState.NEW) {
                schedule.setState(ReviewState.LEARNING);
            }
            if (schedule.getConsecutiveCorrect() >= 3 && schedule.getIntervalDays() >= 21) {
                schedule.setState(ReviewState.MATURE);
            }
            schedule.setMemoryStrength(Math.min(1.0, schedule.getIntervalDays() / 21.0));
        }

        double ease = schedule.getEaseFactor() + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02));
        schedule.setEaseFactor(Math.min(3.0, Math.max(1.3, ease)));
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
