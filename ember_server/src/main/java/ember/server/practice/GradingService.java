package ember.server.practice;

import ember.server.ai.TranslationScoreResponse;
import ember.server.ai.TranslationScoreService;
import ember.server.question.entity.Question;
import ember.server.question.entity.QuestionOption;
import ember.server.question.entity.QuestionType;
import ember.server.question.repository.QuestionRepository;
import ember.server.common.exception.ResourceNotFoundException;
import ember.server.security.AdminPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 客观题自动判分。翻译题需大模型/人工评分，此处返回待评分结果。
 */
@Service
public class GradingService {

    private static final List<String> KEYWORD_SEPARATORS = List.of("、", ",", "，", ";", "；", "|");

    private final ObjectMapper objectMapper;
    private final QuestionRepository questionRepository;
    private final TranslationScoreService translationScoreService;

    public GradingService(ObjectMapper objectMapper, QuestionRepository questionRepository,
                          TranslationScoreService translationScoreService) {
        this.objectMapper = objectMapper;
        this.questionRepository = questionRepository;
        this.translationScoreService = translationScoreService;
    }

    @Transactional(readOnly = true)
    public GradeResponse gradeById(Long questionId, List<String> answers, AdminPrincipal principal) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("题目不存在：" + questionId));
        principal.requireSubjectAccess(question.getSubject().getId());
        return grade(question, answers);
    }

    public GradeResponse grade(Question question, List<String> answers) {
        QuestionType type = question.getType();
        List<String> submitted = answers == null ? List.of() : answers;
        return switch (type) {
            case SINGLE, JUDGE_SINGLE -> gradeSingleChoice(question, submitted);
            case MULTIPLE, JUDGE_MULTI -> gradeMultipleChoice(question, submitted);
            case FILL_SINGLE, FILL_MULTI -> gradeFill(question, submitted);
            case VOCAB -> gradeVocab(question, submitted);
            case SHORT_ANSWER -> gradeShortAnswer(question, submitted);
            case TRANSLATION -> gradeTranslation(question, submitted);
        };
    }

    private GradeResponse gradeTranslation(Question question, List<String> answers) {
        String submitted = answers.isEmpty() ? "" : answers.get(0).trim();
        String reference = question.getAnswer() == null ? "" : question.getAnswer().trim();
        if (submitted.isEmpty()) {
            return new GradeResponse(question.getId(), false, 0, "SIMILARITY",
                    reference, List.of(), List.of(), "未提交译文");
        }
        if (reference.isEmpty()) {
            return new GradeResponse(question.getId(), false, 0, "PENDING_LLM",
                    reference, List.of(), List.of(), "题目缺少参考译文，需人工评分");
        }
        TranslationScoreResponse score = translationScoreService.score(submitted, reference);
        return new GradeResponse(question.getId(), score.passed(), score.score(), score.source(),
                reference, List.of(), score.missingKeywords(), score.feedback());
    }

    private GradeResponse gradeSingleChoice(Question question, List<String> answers) {
        Set<String> correctKeys = correctKeys(question);
        String submitted = answers.isEmpty() ? "" : normalizeKey(answers.get(0));
        boolean correct = correctKeys.size() == 1 && correctKeys.contains(submitted);
        List<String> matched = correct ? List.copyOf(correctKeys) : List.of();
        List<String> missed = correct ? List.of() : List.copyOf(correctKeys);
        return new GradeResponse(question.getId(), correct, correct ? 1 : 0, "AUTO",
                String.join(",", correctKeys), matched, missed, null);
    }

    private GradeResponse gradeMultipleChoice(Question question, List<String> answers) {
        Set<String> correctKeys = correctKeys(question);
        Set<String> submittedKeys = answers.stream()
                .map(this::normalizeKey)
                .filter(key -> !key.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        List<String> matched = correctKeys.stream().filter(submittedKeys::contains).toList();
        List<String> missed = correctKeys.stream().filter(key -> !submittedKeys.contains(key)).toList();
        List<String> wrong = submittedKeys.stream().filter(key -> !correctKeys.contains(key)).toList();
        boolean correct = wrong.isEmpty() && missed.isEmpty() && !submittedKeys.isEmpty();
        double score = correctKeys.isEmpty() ? 0 : (double) matched.size() / correctKeys.size();
        if (!wrong.isEmpty()) {
            score = 0;
        }
        String note = wrong.isEmpty() ? null : "包含错误选项：" + String.join(",", wrong);
        return new GradeResponse(question.getId(), correct, round(score), "AUTO",
                String.join(",", correctKeys), matched, missed, note);
    }

    private GradeResponse gradeFill(Question question, List<String> answers) {
        List<String> expected = splitAnswers(question.getAnswer());
        List<String> matched = new ArrayList<>();
        List<String> missed = new ArrayList<>();
        for (int i = 0; i < expected.size(); i++) {
            String submitted = i < answers.size() ? normalizeText(answers.get(i)) : "";
            if (!submitted.isEmpty() && submitted.equals(normalizeText(expected.get(i)))) {
                matched.add(expected.get(i));
            } else {
                missed.add(expected.get(i));
            }
        }
        boolean correct = !expected.isEmpty() && missed.isEmpty();
        double score = expected.isEmpty() ? 0 : (double) matched.size() / expected.size();
        return new GradeResponse(question.getId(), correct, round(score), "AUTO",
                question.getAnswer(), matched, missed, null);
    }

    private GradeResponse gradeVocab(Question question, List<String> answers) {
        List<String> expected = splitAnswers(question.getAnswer());
        String submitted = answers.isEmpty() ? "" : normalizeText(answers.get(0));
        boolean correct = expected.stream().map(this::normalizeText).anyMatch(submitted::equals)
                && !submitted.isEmpty();
        return new GradeResponse(question.getId(), correct, correct ? 1 : 0, "AUTO",
                question.getAnswer(), correct ? List.of(submitted) : List.of(),
                correct ? List.of() : expected, null);
    }

    private GradeResponse gradeShortAnswer(Question question, List<String> answers) {
        List<String> keywords = splitAnswers(question.getAnswer());
        String submitted = normalizeText(answers.isEmpty() ? "" : answers.get(0));
        List<String> matched = keywords.stream()
                .filter(keyword -> submitted.contains(normalizeText(keyword)))
                .toList();
        List<String> missed = keywords.stream().filter(keyword -> !matched.contains(keyword)).toList();
        if (keywords.isEmpty()) {
            return new GradeResponse(question.getId(), false, 0, "KEYWORD",
                    question.getAnswer(), List.of(), List.of(), "未配置关键词，需人工评分");
        }
        double score = (double) matched.size() / keywords.size();
        boolean correct = score >= 0.6;
        return new GradeResponse(question.getId(), correct, round(score), "KEYWORD",
                question.getAnswer(), matched, missed,
                correct ? null : "关键词命中不足，建议人工复核");
    }

    private Set<String> correctKeys(Question question) {
        return question.getOptions().stream()
                .filter(QuestionOption::isCorrect)
                .map(option -> normalizeKey(option.getKey()))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * 参考答案支持 JSON 数组（多空/关键词）或常见分隔符文本。
     */
    private List<String> splitAnswers(String answer) {
        if (answer == null || answer.isBlank()) {
            return List.of();
        }
        String value = answer.trim();
        if (value.startsWith("[")) {
            try {
                JsonNode node = objectMapper.readTree(value);
                if (node.isArray()) {
                    List<String> items = new ArrayList<>();
                    for (JsonNode item : node) {
                        String text = item.asString("").trim();
                        if (!text.isEmpty()) {
                            items.add(text);
                        }
                    }
                    return items;
                }
            } catch (RuntimeException ignored) {
                // 解析失败则回退为分隔符拆分
            }
        }
        List<String> items = new ArrayList<>();
        String normalized = value;
        for (String separator : KEYWORD_SEPARATORS) {
            normalized = normalized.replace(separator, "|");
        }
        for (String item : normalized.split("\\|")) {
            String text = item.trim();
            if (!text.isEmpty()) {
                items.add(text);
            }
        }
        return items;
    }

    private String normalizeKey(String key) {
        return key == null ? "" : normalizeText(key).toUpperCase(Locale.ROOT);
    }

    private String normalizeText(String value) {
        if (value == null) {
            return "";
        }
        return Normalizer.normalize(value, Normalizer.Form.NFKC)
                .trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
