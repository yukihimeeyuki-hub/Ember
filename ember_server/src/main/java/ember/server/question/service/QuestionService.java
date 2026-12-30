package ember.server.question.service;

import ember.server.category.entity.Category;
import ember.server.category.repository.CategoryRepository;
import ember.server.common.api.PageResult;
import ember.server.common.exception.BusinessException;
import ember.server.common.exception.ResourceNotFoundException;
import ember.server.question.entity.Question;
import ember.server.question.entity.QuestionOption;
import ember.server.question.entity.QuestionStatus;
import ember.server.question.entity.QuestionType;
import ember.server.question.repository.QuestionRepository;
import ember.server.question.web.QuestionOptionRequest;
import ember.server.question.web.QuestionResponse;
import ember.server.question.web.QuestionRequest;
import ember.server.security.AdminPrincipal;
import ember.server.subject.entity.Subject;
import ember.server.subject.repository.SubjectRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Service
public class QuestionService {

    private final QuestionRepository questionRepository;
    private final SubjectRepository subjectRepository;
    private final CategoryRepository categoryRepository;
    private final QuestionPayloadValidator validator;

    public QuestionService(QuestionRepository questionRepository, SubjectRepository subjectRepository,
                           CategoryRepository categoryRepository, QuestionPayloadValidator validator) {
        this.questionRepository = questionRepository;
        this.subjectRepository = subjectRepository;
        this.categoryRepository = categoryRepository;
        this.validator = validator;
    }

    @Transactional(readOnly = true)
    public PageResult<QuestionResponse> list(String keyword, Long subjectId, Long categoryId,
                                             QuestionType type, QuestionStatus status, int page, int size,
                                             AdminPrincipal principal) {
        if (subjectId != null) {
            principal.requireSubjectAccess(subjectId);
        }
        if (categoryId != null) {
            Category category = categoryRepository.findById(categoryId)
                    .orElseThrow(() -> new ResourceNotFoundException("分类不存在：" + categoryId));
            principal.requireSubjectAccess(category.getSubject().getId());
        }
        Set<Long> allowedSubjects = principal.isSuperAdmin() ? null : principal.subjectIds();
        if (allowedSubjects != null && subjectId == null && allowedSubjects.isEmpty()) {
            return new PageResult<>(List.of(), 0);
        }
        String normalized = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        Specification<Question> specification = (root, query, builder) -> {
            var predicates = builder.conjunction();
            if (!normalized.isEmpty()) {
                predicates = builder.and(predicates, builder.like(builder.lower(root.get("stem")), "%" + normalized + "%"));
            }
            if (subjectId != null) {
                predicates = builder.and(predicates, builder.equal(root.get("subject").get("id"), subjectId));
            } else if (allowedSubjects != null) {
                predicates = builder.and(predicates, root.get("subject").get("id").in(allowedSubjects));
            }
            if (categoryId != null) {
                predicates = builder.and(predicates, builder.equal(root.get("category").get("id"), categoryId));
            }
            if (type != null) {
                predicates = builder.and(predicates, builder.equal(root.get("type"), type));
            }
            if (status != null) {
                predicates = builder.and(predicates, builder.equal(root.get("status"), status));
            }
            return predicates;
        };
        var result = questionRepository.findAll(specification,
                PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 100),
                        Sort.by(Sort.Direction.DESC, "updatedAt")));
        return new PageResult<>(result.getContent().stream().map(QuestionResponse::from).toList(),
                result.getTotalElements());
    }

    @Transactional
    public QuestionResponse create(QuestionRequest request, AdminPrincipal principal) {
        principal.requireSubjectAccess(request.subjectId());
        Subject subject = requireSubject(request.subjectId());
        Category category = requireCategory(request.categoryId(), subject.getId());
        validator.validate(request);
        if (request.status() != QuestionStatus.DRAFT && request.status() != QuestionStatus.PENDING) {
            throw new BusinessException("新建题目只能处于草稿或待审核状态");
        }
        Question question = new Question();
        question.setCreatedBy(principal.id());
        apply(question, request, subject, category);
        return QuestionResponse.from(questionRepository.save(question));
    }

    @Transactional
    public QuestionResponse update(Long id, QuestionRequest request, AdminPrincipal principal) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("题目不存在：" + id));
        principal.requireSubjectAccess(question.getSubject().getId());
        principal.requireSubjectAccess(request.subjectId());
        Subject subject = requireSubject(request.subjectId());
        Category category = requireCategory(request.categoryId(), subject.getId());
        validator.validate(request);
        validateTransition(question.getStatus(), request.status());
        if (question.getStatus() == QuestionStatus.PUBLISHED) {
            ensurePublishedContentUnchanged(question, request, subject, category);
        }
        apply(question, request, subject, category);
        return QuestionResponse.from(questionRepository.save(question));
    }

    @Transactional
    public void delete(Long id, AdminPrincipal principal) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("题目不存在：" + id));
        principal.requireSubjectAccess(question.getSubject().getId());
        if (question.getStatus() != QuestionStatus.DRAFT) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "只有草稿题目可以删除，请先将题目退回草稿");
        }
        questionRepository.delete(question);
    }

    private Subject requireSubject(Long subjectId) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("科目不存在：" + subjectId));
        if (!"ENABLED".equals(subject.getStatus())) {
            throw new BusinessException("不能在已停用的科目下创建或编辑题目");
        }
        return subject;
    }

    private Category requireCategory(Long categoryId, Long subjectId) {
        if (categoryId == null) {
            return null;
        }
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("分类不存在：" + categoryId));
        if (!category.getSubject().getId().equals(subjectId)) {
            throw new BusinessException("题目分类必须属于所选科目");
        }
        return category;
    }

    private void validateTransition(QuestionStatus current, QuestionStatus target) {
        if (current == target) {
            if (current == QuestionStatus.PUBLISHED || current == QuestionStatus.ARCHIVED) {
                throw new BusinessException("已发布或已归档的题目不可直接编辑");
            }
            return;
        }
        boolean allowed = switch (current) {
            case DRAFT -> target == QuestionStatus.PENDING;
            case PENDING -> target == QuestionStatus.DRAFT || target == QuestionStatus.PUBLISHED;
            case PUBLISHED -> target == QuestionStatus.ARCHIVED;
            case ARCHIVED -> false;
        };
        if (!allowed) {
            throw new BusinessException("不允许的题目状态流转：" + current + " -> " + target);
        }
    }

    private void ensurePublishedContentUnchanged(Question question, QuestionRequest request,
                                                 Subject subject, Category category) {
        List<QuestionOptionRequest> requestedOptions = request.options() == null ? List.of() : request.options();
        boolean optionsMatch = question.getOptions().size() == requestedOptions.size();
        if (optionsMatch) {
            for (int i = 0; i < requestedOptions.size(); i++) {
                QuestionOption stored = question.getOptions().get(i);
                QuestionOptionRequest requested = requestedOptions.get(i);
                if (!stored.getKey().equals(requested.key().trim())
                        || !stored.getContent().equals(requested.content().trim())
                        || stored.isCorrect() != requested.correct()
                        || !Objects.equals(stored.getSortOrder(), requested.sortOrder() == null ? 0 : requested.sortOrder())) {
                    optionsMatch = false;
                    break;
                }
            }
        }
        boolean unchanged = question.getSubject().getId().equals(subject.getId())
                && Objects.equals(question.getCategory() == null ? null : question.getCategory().getId(),
                category == null ? null : category.getId())
                && question.getType() == request.type()
                && question.getStem().equals(request.stem().trim())
                && Objects.equals(question.getAnswer(), request.answer())
                && Objects.equals(question.getAnalysis(), request.analysis())
                && Objects.equals(question.getDifficulty(), request.difficulty())
                && question.getLanguage().equals(request.language().trim())
                && optionsMatch;
        if (!unchanged) {
            throw new BusinessException("已发布题目内容不可修改，只能归档");
        }
    }

    private void apply(Question question, QuestionRequest request, Subject subject, Category category) {
        question.setSubject(subject);
        question.setCategory(category);
        question.setType(request.type());
        question.setStem(request.stem().trim());
        question.setAnswer(request.answer());
        question.setAnalysis(request.analysis());
        question.setDifficulty(request.difficulty());
        question.setLanguage(request.language().trim());
        question.setStatus(request.status());
        List<QuestionOption> options = request.options() == null ? List.of() : request.options().stream()
                .map(this::toOption)
                .toList();
        question.replaceOptions(options);
    }

    private QuestionOption toOption(QuestionOptionRequest request) {
        QuestionOption option = new QuestionOption();
        option.setKey(request.key().trim());
        option.setContent(request.content().trim());
        option.setCorrect(request.correct());
        option.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        return option;
    }
}
