package ember.server.practice;

import ember.server.client.web.AppPrincipal;
import ember.server.common.api.PageResult;
import ember.server.common.exception.ResourceNotFoundException;
import ember.server.practice.entity.AnswerRecord;
import ember.server.practice.repository.AnswerRecordRepository;
import ember.server.question.entity.Question;
import ember.server.question.repository.QuestionRepository;
import ember.server.review.service.ReviewService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

@Service
public class ClientPracticeService {

    private final GradingService gradingService;
    private final QuestionRepository questionRepository;
    private final AnswerRecordRepository answerRecordRepository;
    private final ReviewService reviewService;
    private final ObjectMapper objectMapper;

    public ClientPracticeService(GradingService gradingService, QuestionRepository questionRepository,
                                 AnswerRecordRepository answerRecordRepository, ReviewService reviewService,
                                 ObjectMapper objectMapper) {
        this.gradingService = gradingService;
        this.questionRepository = questionRepository;
        this.answerRecordRepository = answerRecordRepository;
        this.reviewService = reviewService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public GradeResponse submit(AppPrincipal user, SubmitAnswerRequest request) {
        Question question = questionRepository.findById(request.questionId())
                .orElseThrow(() -> new ResourceNotFoundException("题目不存在：" + request.questionId()));
        GradeResponse grade = gradingService.grade(question, request.answers());

        AnswerRecord record = new AnswerRecord();
        record.setUserId(user.id());
        record.setQuestion(question);
        record.setAnswers(objectMapper.writeValueAsString(
                request.answers() == null ? List.of() : request.answers()));
        record.setCorrect(grade.correct());
        record.setScore(grade.score());
        record.setJudgedBy(grade.judgedBy());
        record.setDurationMs(request.durationMs());
        answerRecordRepository.save(record);
        reviewService.registerIfAbsent(user.id(), question);
        return grade;
    }

    @Transactional(readOnly = true)
    public PageResult<AnswerRecordResponse> history(Long userId, int page, int size) {
        var result = answerRecordRepository.findByUserId(userId,
                PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 100),
                        Sort.by(Sort.Direction.DESC, "createdAt")));
        List<AnswerRecordResponse> items = new ArrayList<>();
        for (AnswerRecord record : result.getContent()) {
            items.add(AnswerRecordResponse.of(record, parseAnswers(record.getAnswers())));
        }
        return new PageResult<>(items, result.getTotalElements());
    }

    private List<String> parseAnswers(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            var node = objectMapper.readTree(json);
            List<String> values = new ArrayList<>();
            if (node.isArray()) {
                for (var item : node) {
                    values.add(item.asString(""));
                }
            }
            return values;
        } catch (RuntimeException ex) {
            return List.of();
        }
    }
}
