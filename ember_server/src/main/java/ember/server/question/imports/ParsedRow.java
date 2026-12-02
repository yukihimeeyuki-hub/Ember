package ember.server.question.imports;

/**
 * 解析后的原始导入行（未校验）。
 */
record ParsedRow(
        int rowNumber,
        String subject,
        String category,
        String type,
        String stem,
        String options,
        String answer,
        String analysis,
        String difficulty,
        String language,
        String status
) {
}
