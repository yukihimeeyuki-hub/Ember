package ember.server.question.imports;

import ember.server.category.entity.Category;
import ember.server.category.repository.CategoryRepository;
import ember.server.common.exception.BusinessException;
import ember.server.question.entity.QuestionStatus;
import ember.server.question.entity.QuestionType;
import ember.server.question.service.QuestionPayloadValidator;
import ember.server.question.service.QuestionService;
import ember.server.question.web.QuestionOptionRequest;
import ember.server.question.web.QuestionRequest;
import ember.server.security.AdminPrincipal;
import ember.server.subject.entity.Subject;
import ember.server.subject.repository.SubjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 批量导入：解析 → 逐行校验 → 全部通过后整批写入。
 */
@Service
public class QuestionImportService {

    private final QuestionImportParser parser;
    private final SubjectRepository subjectRepository;
    private final CategoryRepository categoryRepository;
    private final QuestionPayloadValidator validator;
    private final QuestionService questionService;
    private final ObjectMapper objectMapper;

    public QuestionImportService(QuestionImportParser parser, SubjectRepository subjectRepository,
                                 CategoryRepository categoryRepository, QuestionPayloadValidator validator,
                                 QuestionService questionService, ObjectMapper objectMapper) {
        this.parser = parser;
        this.subjectRepository = subjectRepository;
        this.categoryRepository = categoryRepository;
        this.validator = validator;
        this.questionService = questionService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public ImportResult preview(MultipartFile file, AdminPrincipal principal) {
        List<EvaluatedRow> evaluated = evaluate(file, principal);
        return buildResult(false, 0, evaluated);
    }

    @Transactional
    public ImportResult commit(MultipartFile file, AdminPrincipal principal) {
        List<EvaluatedRow> evaluated = evaluate(file, principal);
        long invalid = evaluated.stream().filter(row -> !row.result().valid()).count();
        if (invalid > 0) {
            return buildResult(false, 0, evaluated);
        }
        for (EvaluatedRow row : evaluated) {
            questionService.create(row.request(), principal);
        }
        return buildResult(true, evaluated.size(), evaluated);
    }

    private ImportResult buildResult(boolean committed, int imported, List<EvaluatedRow> rows) {
        int invalid = (int) rows.stream().filter(row -> !row.result().valid()).count();
        return new ImportResult(committed, imported, invalid, rows.stream().map(EvaluatedRow::result).toList());
    }

    private List<EvaluatedRow> evaluate(MultipartFile file, AdminPrincipal principal) {
        List<ParsedRow> parsedRows = parser.parse(file);
        List<EvaluatedRow> evaluated = new ArrayList<>(parsedRows.size());
        for (ParsedRow row : parsedRows) {
            evaluated.add(evaluateRow(row, principal));
        }
        if (evaluated.isEmpty()) {
            throw new BusinessException("导入文件中没有数据行");
        }
        return evaluated;
    }

    private EvaluatedRow evaluateRow(ParsedRow row, AdminPrincipal principal) {
        List<String> errors = new ArrayList<>();
        Subject subject = null;
        String subjectName = trim(row.subject());
        if (subjectName.isEmpty()) {
            errors.add("科目不能为空");
        } else {
            subject = subjectRepository.findByNameIgnoreCase(subjectName).orElse(null);
            if (subject == null) {
                errors.add("科目不存在：" + subjectName);
            } else if (!"ENABLED".equals(subject.getStatus())) {
                errors.add("科目已停用：" + subjectName);
            } else if (!principal.canAccessSubject(subject.getId())) {
                errors.add("无权访问该科目：" + subjectName);
            }
        }

        Category category = null;
        String categoryName = trim(row.category());
        if (!categoryName.isEmpty() && subject != null) {
            List<Category> matches = categoryRepository.findBySubject_IdAndNameIgnoreCase(subject.getId(), categoryName);
            if (matches.isEmpty()) {
                errors.add("分类不存在：" + categoryName);
            } else if (matches.size() > 1) {
                errors.add("分类名称在该科目下不唯一，请改用唯一名称：" + categoryName);
            } else {
                category = matches.get(0);
            }
        }

        QuestionType type = parseType(row.type(), errors);
        QuestionStatus status = parseStatus(row.status(), errors);
        Integer difficulty = parseDifficulty(row.difficulty(), errors);
        String language = trim(row.language());
        if (language.isEmpty() && subject != null) {
            language = subject.getLanguage();
        }
        if (language.isEmpty()) {
            errors.add("语言不能为空");
        }

        List<QuestionOptionRequest> options = parseOptions(row.options(), type, errors);
        String stem = trim(row.stem());
        if (stem.isEmpty()) {
            errors.add("题干不能为空");
        }

        QuestionRequest request = null;
        if (errors.isEmpty() && subject != null) {
            request = new QuestionRequest(
                    subject.getId(),
                    category == null ? null : category.getId(),
                    type,
                    stem,
                    options,
                    emptyToNull(row.answer()),
                    emptyToNull(row.analysis()),
                    difficulty,
                    language,
                    status
            );
            try {
                validator.validate(request);
            } catch (BusinessException ex) {
                errors.add(ex.getMessage());
                request = null;
            }
        }
        if (status != null && status != QuestionStatus.DRAFT && status != QuestionStatus.PENDING) {
            errors.add("导入仅支持草稿或待审核状态");
            request = null;
        }

        ImportRowResult result = new ImportRowResult(
                row.rowNumber(),
                errors.isEmpty(),
                errors,
                subjectName,
                categoryName,
                type == null ? trim(row.type()) : type.name(),
                stem,
                status == null ? trim(row.status()) : status.name()
        );
        return new EvaluatedRow(result, errors.isEmpty() ? request : null);
    }

    private QuestionType parseType(String raw, List<String> errors) {
        String value = trim(raw).toUpperCase(Locale.ROOT);
        if (value.isEmpty()) {
            errors.add("题型不能为空");
            return null;
        }
        Map<String, QuestionType> labels = Map.ofEntries(
                Map.entry("单选", QuestionType.SINGLE),
                Map.entry("单选题", QuestionType.SINGLE),
                Map.entry("多选", QuestionType.MULTIPLE),
                Map.entry("多选题", QuestionType.MULTIPLE),
                Map.entry("单空填空", QuestionType.FILL_SINGLE),
                Map.entry("填空题", QuestionType.FILL_SINGLE),
                Map.entry("多空填空", QuestionType.FILL_MULTI),
                Map.entry("判断", QuestionType.JUDGE_SINGLE),
                Map.entry("判断题", QuestionType.JUDGE_SINGLE),
                Map.entry("多项判断", QuestionType.JUDGE_MULTI),
                Map.entry("简答题", QuestionType.SHORT_ANSWER),
                Map.entry("词汇题", QuestionType.VOCAB),
                Map.entry("翻译题", QuestionType.TRANSLATION)
        );
        if (labels.containsKey(value)) {
            return labels.get(value);
        }
        for (QuestionType type : QuestionType.values()) {
            if (type.name().equals(value)) {
                return type;
            }
        }
        errors.add("无法识别的题型：" + trim(raw));
        return null;
    }

    private QuestionStatus parseStatus(String raw, List<String> errors) {
        String value = trim(raw);
        if (value.isEmpty()) {
            return QuestionStatus.DRAFT;
        }
        if ("草稿".equals(value)) {
            return QuestionStatus.DRAFT;
        }
        if ("待审核".equals(value)) {
            return QuestionStatus.PENDING;
        }
        try {
            return QuestionStatus.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            errors.add("无法识别的状态：" + value);
            return null;
        }
    }

    private Integer parseDifficulty(String raw, List<String> errors) {
        String value = trim(raw);
        if (value.isEmpty()) {
            return 3;
        }
        try {
            int difficulty = Integer.parseInt(value);
            if (difficulty < 1 || difficulty > 5) {
                errors.add("难度必须是 1-5 的整数");
                return null;
            }
            return difficulty;
        } catch (NumberFormatException ex) {
            errors.add("难度必须是 1-5 的整数");
            return null;
        }
    }

    private List<QuestionOptionRequest> parseOptions(String raw, QuestionType type, List<String> errors) {
        String value = trim(raw);
        if (value.isEmpty()) {
            return List.of();
        }
        try {
            JsonNode node = objectMapper.readTree(value);
            if (!node.isArray()) {
                errors.add("选项必须是 JSON 数组");
                return List.of();
            }
            List<QuestionOptionRequest> options = new ArrayList<>();
            int order = 0;
            for (JsonNode item : node) {
                String key = item.path("key").asString("");
                String content = item.path("content").asString("");
                if (key.isBlank() || content.isBlank()) {
                    errors.add("选项的 key 与 content 不能为空");
                    return List.of();
                }
                options.add(new QuestionOptionRequest(
                        key,
                        content,
                        item.path("correct").asBoolean(false),
                        item.path("sortOrder").isNumber() ? item.path("sortOrder").asInt() : order
                ));
                order++;
            }
            return options;
        } catch (RuntimeException ex) {
            errors.add("选项 JSON 解析失败");
            return List.of();
        }
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private String emptyToNull(String value) {
        String trimmed = trim(value);
        return trimmed.isEmpty() ? null : trimmed;
    }

    private record EvaluatedRow(ImportRowResult result, QuestionRequest request) {
    }
}
