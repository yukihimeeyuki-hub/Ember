package ember.server.question.imports;

import java.util.List;

/**
 * 批量导入的单行校验结果。
 */
public record ImportRowResult(
        int rowNumber,
        boolean valid,
        List<String> errors,
        String subject,
        String category,
        String type,
        String stem,
        String status
) {
}
