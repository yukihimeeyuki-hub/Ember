package ember.server.ai;

/**
 * 翻译评分器抽象，便于在本地相似度与外部大模型之间切换。
 */
public interface TranslationScorer {

    TranslationScoreResponse score(String answer, String reference);
}
