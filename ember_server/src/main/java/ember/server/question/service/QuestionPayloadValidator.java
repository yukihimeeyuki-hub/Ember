package ember.server.question.service;

import ember.server.common.exception.BusinessException;
import ember.server.question.entity.QuestionType;
import ember.server.question.web.QuestionOptionRequest;
import ember.server.question.web.QuestionRequest;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 题目内容规则校验，供单条 CRUD 与批量导入共用。
 */
@Component
public class QuestionPayloadValidator {

    private static final Set<QuestionType> OPTION_TYPES = Set.of(
            QuestionType.SINGLE, QuestionType.MULTIPLE, QuestionType.JUDGE_SINGLE, QuestionType.JUDGE_MULTI
    );

    public boolean requiresOptions(QuestionType type) {
        return OPTION_TYPES.contains(type);
    }

    public void validate(QuestionRequest request) {
        String text = request.stem()
                .replaceAll("(?is)<script\\b[^>]*>.*?</script>", "")
                .replaceAll("(?is)<style\\b[^>]*>.*?</style>", "")
                .replaceAll("(?s)<[^>]*>", "")
                .replace("&nbsp;", "")
                .replace("&#160;", "")
                .trim();
        if (text.isEmpty()) {
            throw new BusinessException("题干不能为空");
        }
        List<QuestionOptionRequest> options = request.options() == null ? List.of() : request.options();
        boolean requiresOptions = requiresOptions(request.type());
        if (requiresOptions && options.size() < 2) {
            throw new BusinessException("该题型至少需要两个选项");
        }
        if (!requiresOptions && !options.isEmpty()) {
            throw new BusinessException("该题型不支持选项");
        }
        if (requiresOptions) {
            Set<String> keys = new HashSet<>();
            for (QuestionOptionRequest option : options) {
                if (!keys.add(option.key().trim().toLowerCase(Locale.ROOT))) {
                    throw new BusinessException("选项标识不能重复");
                }
            }
            long correctCount = options.stream().filter(QuestionOptionRequest::correct).count();
            if (request.type() == QuestionType.SINGLE || request.type() == QuestionType.JUDGE_SINGLE) {
                if (correctCount != 1) {
                    throw new BusinessException("单选题必须且只能有一个正确选项");
                }
            } else if (correctCount < 1) {
                throw new BusinessException("至少需要一个正确选项");
            }
        } else if (request.answer() == null || request.answer().isBlank()) {
            throw new BusinessException("请填写参考答案");
        }
    }
}
