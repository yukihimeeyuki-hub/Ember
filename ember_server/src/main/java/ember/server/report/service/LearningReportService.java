package ember.server.report.service;

import ember.server.common.exception.BusinessException;
import ember.server.practice.repository.AnswerRecordRepository;
import ember.server.report.web.LearningReportResponse;
import ember.server.review.service.ReviewService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 客户端学习报告聚合：按用户统计答题、时长、连续学习天数、科目/题型正确率与薄弱题目。
 */
@Service
public class LearningReportService {

    private static final int MIN_DAYS = 7;
    private static final int MAX_DAYS = 90;
    private static final int WEAK_QUESTION_LIMIT = 5;

    private final AnswerRecordRepository answerRecordRepository;
    private final ReviewService reviewService;

    public LearningReportService(AnswerRecordRepository answerRecordRepository, ReviewService reviewService) {
        this.answerRecordRepository = answerRecordRepository;
        this.reviewService = reviewService;
    }

    @Transactional(readOnly = true)
    public LearningReportResponse overview(Long userId, int requestedDays) {
        if (requestedDays < MIN_DAYS || requestedDays > MAX_DAYS) {
            throw new BusinessException("统计天数需在 " + MIN_DAYS + " 到 " + MAX_DAYS + " 之间");
        }
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);
        Instant now = Instant.now();

        long totalAnswers = answerRecordRepository.countByUserId(userId);
        long correctAnswers = answerRecordRepository.countByUserIdAndCorrectTrue(userId);
        long totalDuration = answerRecordRepository.sumDurationByUserId(userId);

        List<Instant> createdTimes = answerRecordRepository.findCreatedAtByUserId(userId);
        Set<LocalDate> studyDates = new HashSet<>();
        long todayAnswers = 0;
        for (Instant createdAt : createdTimes) {
            if (createdAt == null) {
                continue;
            }
            LocalDate date = createdAt.atZone(zone).toLocalDate();
            studyDates.add(date);
            if (date.equals(today)) {
                todayAnswers++;
            }
        }
        int streak = currentStreak(studyDates, today);

        List<LearningReportResponse.DailyActivity> daily = buildDaily(userId, today, requestedDays, zone);
        List<LearningReportResponse.SubjectStat> subjects = buildSubjects(userId);
        List<LearningReportResponse.TypeStat> types = buildTypes(userId);
        List<LearningReportResponse.WeakQuestion> weakQuestions = buildWeakQuestions(userId);

        LearningReportResponse.Summary summary = new LearningReportResponse.Summary(
                totalAnswers,
                correctAnswers,
                ratio(correctAnswers, totalAnswers),
                studyDates.size(),
                streak,
                totalDuration,
                totalAnswers == 0 ? 0 : Math.round((double) totalDuration / totalAnswers),
                todayAnswers
        );
        return new LearningReportResponse(
                summary,
                daily,
                subjects,
                types,
                weakQuestions,
                reviewService.stats(userId),
                now
        );
    }

    private int currentStreak(Set<LocalDate> studyDates, LocalDate today) {
        LocalDate cursor = studyDates.contains(today) ? today : today.minusDays(1);
        int streak = 0;
        while (studyDates.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private List<LearningReportResponse.DailyActivity> buildDaily(Long userId, LocalDate today, int days, ZoneId zone) {
        LocalDate start = today.minusDays(days - 1L);
        Instant from = start.atStartOfDay(zone).toInstant();
        Map<LocalDate, long[]> buckets = new HashMap<>();
        for (Object[] row : answerRecordRepository.findActivitySince(userId, from)) {
            if (row[0] == null) {
                continue;
            }
            LocalDate date = ((Instant) row[0]).atZone(zone).toLocalDate();
            long[] values = buckets.computeIfAbsent(date, ignored -> new long[3]);
            values[0]++;
            if (Boolean.TRUE.equals(row[1])) {
                values[1]++;
            }
            values[2] += row[2] instanceof Number number ? number.longValue() : 0;
        }
        List<LearningReportResponse.DailyActivity> result = new ArrayList<>(days);
        for (int i = 0; i < days; i++) {
            LocalDate date = start.plusDays(i);
            long[] values = buckets.getOrDefault(date, new long[3]);
            result.add(new LearningReportResponse.DailyActivity(
                    date.toString(),
                    values[0],
                    values[1],
                    ratio(values[1], values[0]),
                    values[2]
            ));
        }
        return result;
    }

    private List<LearningReportResponse.SubjectStat> buildSubjects(Long userId) {
        List<LearningReportResponse.SubjectStat> result = new ArrayList<>();
        for (Object[] row : answerRecordRepository.countBySubjectForUser(userId)) {
            long answers = asLong(row[2]);
            long correct = asLong(row[3]);
            result.add(new LearningReportResponse.SubjectStat(
                    row[0] instanceof Number number ? number.longValue() : null,
                    String.valueOf(row[1]),
                    answers,
                    correct,
                    ratio(correct, answers)
            ));
        }
        return result;
    }

    private List<LearningReportResponse.TypeStat> buildTypes(Long userId) {
        Map<String, long[]> buckets = new LinkedHashMap<>();
        for (Object[] row : answerRecordRepository.countByTypeForUser(userId)) {
            long answers = asLong(row[1]);
            long correct = asLong(row[2]);
            buckets.put(String.valueOf(row[0]), new long[]{answers, correct});
        }
        List<LearningReportResponse.TypeStat> result = new ArrayList<>(buckets.size());
        for (Map.Entry<String, long[]> entry : buckets.entrySet()) {
            long answers = entry.getValue()[0];
            long correct = entry.getValue()[1];
            result.add(new LearningReportResponse.TypeStat(
                    entry.getKey(), answers, correct, ratio(correct, answers)));
        }
        return result;
    }

    private List<LearningReportResponse.WeakQuestion> buildWeakQuestions(Long userId) {
        List<LearningReportResponse.WeakQuestion> result = new ArrayList<>();
        for (Object[] row : answerRecordRepository.findWeakQuestions(
                userId, PageRequest.of(0, WEAK_QUESTION_LIMIT))) {
            result.add(new LearningReportResponse.WeakQuestion(
                    row[0] instanceof Number number ? number.longValue() : null,
                    plainText(String.valueOf(row[1])),
                    String.valueOf(row[2]),
                    String.valueOf(row[3]),
                    asLong(row[4]),
                    row[5] instanceof Instant instant ? instant : null
            ));
        }
        return result;
    }

    private long asLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0;
    }

    private double ratio(long numerator, long denominator) {
        if (denominator <= 0) {
            return 0;
        }
        return Math.round((double) numerator / denominator * 10000.0) / 10000.0;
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
