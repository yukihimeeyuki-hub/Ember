package ember.server.practice;

import ember.server.common.exception.BusinessException;
import ember.server.common.exception.ResourceNotFoundException;
import ember.server.question.entity.Question;
import ember.server.question.entity.QuestionOption;
import ember.server.question.entity.QuestionStatus;
import ember.server.question.repository.QuestionRepository;
import ember.server.security.AdminPrincipal;
import ember.server.subject.repository.SubjectRepository;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 随机组卷：题目顺序与选项顺序打乱，答案标记随选项移动（key 不变）。
 */
@Service
public class PaperService {

    private final QuestionRepository questionRepository;
    private final SubjectRepository subjectRepository;
    private final SecureRandom random = new SecureRandom();

    public PaperService(QuestionRepository questionRepository, SubjectRepository subjectRepository) {
        this.questionRepository = questionRepository;
        this.subjectRepository = subjectRepository;
    }

    @Transactional(readOnly = true)
    public PaperResponse generate(PaperRequest request) {
        return generateInternal(request);
    }

    @Transactional(readOnly = true)
    public PaperResponse generate(PaperRequest request, AdminPrincipal principal) {
        principal.requireSubjectAccess(request.subjectId());
        return generateInternal(request);
    }

    private PaperResponse generateInternal(PaperRequest request) {
        subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> new ResourceNotFoundException("科目不存在：" + request.subjectId()));
        int count = request.count() == null ? 10 : request.count();
        Specification<Question> specification = (root, query, builder) -> {
            var predicates = builder.and(
                    builder.equal(root.get("status"), QuestionStatus.PUBLISHED),
                    builder.equal(root.get("subject").get("id"), request.subjectId())
            );
            if (request.categoryId() != null) {
                predicates = builder.and(predicates,
                        builder.equal(root.get("category").get("id"), request.categoryId()));
            }
            if (request.types() != null && !request.types().isEmpty()) {
                predicates = builder.and(predicates, root.get("type").in(request.types()));
            }
            if (request.minDifficulty() != null) {
                predicates = builder.and(predicates,
                        builder.greaterThanOrEqualTo(root.get("difficulty"), request.minDifficulty()));
            }
            if (request.maxDifficulty() != null) {
                predicates = builder.and(predicates,
                        builder.lessThanOrEqualTo(root.get("difficulty"), request.maxDifficulty()));
            }
            return predicates;
        };
        List<Question> candidates = new ArrayList<>(questionRepository.findAll(specification));
        if (candidates.isEmpty()) {
            throw new BusinessException("没有符合条件的已发布题目，请先发布题目或放宽筛选条件");
        }
        Collections.shuffle(candidates, random);
        List<Question> selected = candidates.subList(0, Math.min(count, candidates.size()));
        boolean shuffleOptions = request.shuffleOptions() == null || request.shuffleOptions();
        List<PaperQuestion> questions = selected.stream()
                .map(question -> toPaperQuestion(question, shuffleOptions))
                .toList();
        return new PaperResponse(request.subjectId(), request.categoryId(), count,
                questions.size(), questions);
    }

    private PaperQuestion toPaperQuestion(Question question, boolean shuffleOptions) {
        List<QuestionOption> options = new ArrayList<>(question.getOptions());
        if (shuffleOptions) {
            Collections.shuffle(options, random);
        }
        return new PaperQuestion(
                question.getId(),
                question.getSubject().getId(),
                question.getCategory() == null ? null : question.getCategory().getId(),
                question.getType(),
                question.getStem(),
                question.getDifficulty(),
                question.getLanguage(),
                options.stream().map(option -> new PaperQuestion.PaperOption(option.getKey(), option.getContent())).toList()
        );
    }
}
