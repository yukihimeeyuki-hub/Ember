package ember.server.ai;

import ember.server.common.exception.BusinessException;
import ember.server.common.exception.ResourceNotFoundException;
import ember.server.question.entity.Question;
import ember.server.question.repository.QuestionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 翻译评分服务：优先调用大模型，失败或未配置时降级为本地相似度评分。
 */
@Service
public class TranslationScoreService {

    private static final Logger log = LoggerFactory.getLogger(TranslationScoreService.class);

    private final LlmTranslationScorer llmScorer;
    private final SimilarityTranslationScorer similarityScorer;
    private final QuestionRepository questionRepository;

    public TranslationScoreService(LlmTranslationScorer llmScorer,
                                   SimilarityTranslationScorer similarityScorer,
                                   QuestionRepository questionRepository) {
        this.llmScorer = llmScorer;
        this.similarityScorer = similarityScorer;
        this.questionRepository = questionRepository;
    }

    public TranslationScoreResponse score(TranslationScoreRequest request) {
        String reference = request.reference();
        if ((reference == null || reference.isBlank()) && request.questionId() != null) {
            Question question = questionRepository.findById(request.questionId())
                    .orElseThrow(() -> new ResourceNotFoundException("题目不存在：" + request.questionId()));
            reference = question.getAnswer();
        }
        if (reference == null || reference.isBlank()) {
            throw new BusinessException("请提供参考译文或指定带参考答案的题目");
        }
        return score(request.answer(), reference);
    }

    public TranslationScoreResponse score(String answer, String reference) {
        TranslationScoreResponse result = null;
        if (llmScorer.isEnabled()) {
            try {
                result = llmScorer.score(answer, reference);
            } catch (RuntimeException ex) {
                log.warn("大模型翻译评分不可用，降级为本地相似度评分：{}", ex.getMessage());
            }
        }
        return result != null ? result : similarityScorer.score(answer, reference);
    }
}
