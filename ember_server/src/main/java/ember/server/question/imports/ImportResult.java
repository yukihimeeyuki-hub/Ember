package ember.server.question.imports;

import java.util.List;

/**
 * 批量导入预览/提交结果。提交时若有任意行校验失败，则整批不写入。
 */
public record ImportResult(
        boolean committed,
        int importedCount,
        int invalidCount,
        List<ImportRowResult> rows
) {
}
